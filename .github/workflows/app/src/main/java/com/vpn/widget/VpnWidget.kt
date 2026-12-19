package com.vpn.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Base64
import android.widget.RemoteViews
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

class VpnWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateAll(context, appWidgetManager, appWidgetIds)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == "com.vpn.widget.REFRESH") {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, VpnWidget::class.java))
            updateAll(context, mgr, ids)
        }
    }

    private fun updateAll(context: Context, mgr: AppWidgetManager, ids: IntArray) {
        val intent = Intent(context, VpnWidget::class.java).apply { action = "com.vpn.widget.REFRESH" }
        val pi = PendingIntent.getBroadcast(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        for (id in ids) {
            val views = RemoteViews(context.packageName, R.layout.widget_layout)
            views.setOnClickPendingIntent(R.id.widget_root, pi)
            mgr.updateAppWidget(id, views)
        }

        thread {
            val text = try {
                val url = URL("http://62.60.234.72:8080/cabinet/panel/monitor.json")
                val conn = url.openConnection() as HttpURLConnection
                conn.connectTimeout = 5000
                conn.readTimeout = 5000
                val auth = Base64.encodeToString("admin:12121212".toByteArray(), Base64.NO_WRAP)
                conn.setRequestProperty("Authorization", "Basic $auth")
                val body = conn.inputStream.bufferedReader().readText()
                val j = JSONObject(body)
                val sys = j.getJSONObject("system")
                val online = j.optInt("online_keys", 0)
                val total = j.optInt("total_keys", 0)
                val cpu = sys.optString("cpu_pct", "—")
                val ram = sys.optInt("ram_pct", 0)
                val rx = sys.optDouble("rx_mbps", 0.0)
                val tx = sys.optDouble("tx_mbps", 0.0)
                val upd = j.optString("updated", "")
                "Онлайн: $online/$total  |  CPU: $cpu%  RAM: $ram%\n↓${"%.1f".format(rx)}  ↑${"%.1f".format(tx)} Мбит/с  ($upd)"
            } catch (e: Exception) {
                "Ошибка: ${e.message?.take(40)}"
            }

            for (id in ids) {
                val views = RemoteViews(context.packageName, R.layout.widget_layout)
                views.setTextViewText(R.id.tv_status, text)
                views.setOnClickPendingIntent(R.id.widget_root, pi)
                mgr.updateAppWidget(id, views)
            }
        }
    }
}
