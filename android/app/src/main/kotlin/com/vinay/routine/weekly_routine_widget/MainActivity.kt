package com.vinay.routine.weekly_routine_widget

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodCall
import io.flutter.plugin.common.MethodChannel

class MainActivity : FlutterActivity()
{
    private var methodChannel: MethodChannel? = null

    override fun configureFlutterEngine(flutterEngine: FlutterEngine)
    {
        super.configureFlutterEngine(flutterEngine)
        val channel = MethodChannel(
            flutterEngine.dartExecutor.binaryMessenger,
            SchemaKeys.NATIVE_CHANNEL,
        )
        channel.setMethodCallHandler(
            object : MethodChannel.MethodCallHandler
            {
                override fun onMethodCall(call: MethodCall, result: MethodChannel.Result)
                {
                    handleNativeCall(call, result)
                }
            },
        )
        methodChannel = channel
    }

    override fun cleanUpFlutterEngine(flutterEngine: FlutterEngine)
    {
        methodChannel?.setMethodCallHandler(null)
        methodChannel = null
        super.cleanUpFlutterEngine(flutterEngine)
    }

    private fun handleNativeCall(call: MethodCall, result: MethodChannel.Result)
    {
        when (call.method)
        {
            SchemaKeys.METHOD_RESCHEDULE ->
            {
                ReminderScheduler.rescheduleAll(applicationContext)
                result.success(null)
            }
            SchemaKeys.METHOD_REQUEST_PERMISSIONS ->
            {
                if (Build.VERSION.SDK_INT >= 33 &&
                    checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                )
                {
                    requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
                }
                result.success(null)
            }
            else ->
            {
                result.notImplemented()
            }
        }
    }
}
