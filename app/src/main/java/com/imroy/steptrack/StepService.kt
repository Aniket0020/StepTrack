package com.imroy.steptrack

import android.app.*
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import java.time.LocalDate

class StepService : Service(), SensorEventListener {
    private lateinit var manager: SensorManager
    private var sensor: Sensor? = null
    private val prefs by lazy { getSharedPreferences("steptrack", Context.MODE_PRIVATE) }

    override fun onCreate() {
        super.onCreate()
        createChannel()
        val notification = NotificationCompat.Builder(this, "steps")
            .setContentTitle("StepTrack is counting")
            .setContentText("Your daily activity tracking is active")
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setOngoing(true).build()
        startForeground(7, notification)
        manager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        sensor = manager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
        sensor?.let { manager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL) }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        val total = event?.values?.firstOrNull()?.toLong() ?: return
        val today = LocalDate.now().toString()
        val savedDate = prefs.getString("date", "")
        val baseline = if (savedDate == today) prefs.getLong("baseline", total) else total
        if (savedDate != today) prefs.edit().putString("date", today).putLong("baseline", total).apply()
        val steps = (total - baseline).coerceAtLeast(0)
        prefs.edit().putLong("today_steps", steps).putLong("sensor_total", total).apply()
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int) = START_STICKY
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onDestroy() { manager.unregisterListener(this); super.onDestroy() }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel("steps", "Step tracking", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }
}
