package com.wind.mdm.service.vpn


import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.VpnService

object VpnPermissionManager {

    const val VPN_REQUEST_CODE = 1001

    fun prepareVpn(context: Context): Intent? {
        return VpnService.prepare(context)
    }

    fun startDisableWebViewVpn(context: Context){
        val intent = Intent(context, WebViewBlockerVpnService::class.java)
        intent.action = "START_DISABLE_WEBVIEW_VPN"
        context.startService(intent)
    }

    fun startWhatsAppVpn(context: Context){
        val intent = Intent(context, WhatsAppDnsBlockerVpnService::class.java)
        intent.action = "ADD_DOMAIN"
        context.startService(intent)
    }


    fun startIpv4Vpn(context: Context){
        val intent = Intent(context, IPv4OnlyVpnService::class.java)
        intent.action = "START_IPV6_VPN"
        context.startService(intent)
    }

    fun stopIpv4Vpn(context: Context) {
        val intent = Intent(context, IPv4OnlyVpnService::class.java)
        intent.action = "STOP"
        context.startService(intent)
    }


    fun startForceProxyVpn(context: Context,proxyConfig: ProxyConfig){
        val intent = Intent(context, ProxyVpnService::class.java)
        intent.action = "ACTION_START_FORCE_PROXY_VPN"
        intent.putExtra("host",proxyConfig.host)
        intent.putExtra("port",proxyConfig.port)
        context.startService(intent)
    }
    fun stopForceProxyVpn(context: Context) {
        val intent = Intent(context, ProxyVpnService::class.java)
        intent.action = "STOP"
        context.startService(intent)
    }



    fun startVpn(context: Context) {
        context.startForegroundService(
            Intent(context, MdmVpnService::class.java)
        )
    }
    fun stopVpn(context: Context) {
        val intent = Intent(context, MdmVpnService::class.java)
        intent.action = "STOP"
        context.startService(intent)
    }


    fun stopWebViewVpn(context: Context) {
        val intent = Intent(context, WebViewBlockerVpnService::class.java)
        intent.action = "STOP"
        context.startService(intent)
    }

    fun stopWhatsAppVpn(context: Context) {
        val intent = Intent(context, WhatsAppDnsBlockerVpnService::class.java)
        intent.action = "STOP"
        context.startService(intent)
    }
    fun requestVpnPermission(activity: Activity) {


        val intent = prepareVpn(activity)
        if (intent != null) {
            activity.startActivityForResult(intent, VPN_REQUEST_CODE)
        } else {
            startVpn(activity)
        }
    }


}


