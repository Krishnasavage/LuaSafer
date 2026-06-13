package com.example.server

import android.util.Log
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStream
import java.io.PrintWriter
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.util.Collections
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlin.concurrent.thread

class SecurePasteServer(
    private val port: Int = 8484,
    private val scope: CoroutineScope,
    private val getPasteContent: suspend (slug: String) -> Pair<String, Boolean>?, // returns Code and whether browser validation is on
    private val onHit: (slug: String, isExecutor: Boolean) -> Unit
) {
    private var serverSocket: ServerSocket? = null
    private var isRunning = false

    fun start() {
        if (isRunning) return
        isRunning = true
        thread(start = true, name = "AuroraSecurePasteServer") {
            try {
                serverSocket = ServerSocket(port)
                Log.d("SecurePasteServer", "Server listening on port $port")
                while (isRunning) {
                    val socket = serverSocket?.accept() ?: break
                    thread { handleConnection(socket) }
                }
            } catch (e: Exception) {
                Log.e("SecurePasteServer", "Server error structure: ${e.message}")
            }
        }
    }

    fun stop() {
        isRunning = false
        try {
            serverSocket?.close()
        } catch (e: Exception) {
            Log.e("SecurePasteServer", "Error closing server: ${e.message}")
        }
    }

    private fun handleConnection(socket: Socket) {
        try {
            val reader = BufferedReader(InputStreamReader(socket.inputStream))
            val headerLine = reader.readLine() ?: return
            Log.d("SecurePasteServer", "Incoming line: $headerLine")

            val parts = headerLine.split(" ")
            if (parts.size < 2) {
                socket.close()
                return
            }

            val path = parts[1] // e.g. "/raw/phantom"

            // Scan headers
            var isRobloxExecutor = false
            var line: String?
            while (reader.readLine().also { line = it } != null) {
                if (line.isNullOrBlank()) break
                val lowerLine = line!!.lowercase()
                Log.d("SecurePasteServer", "Header: $line")
                if (lowerLine.startsWith("user-agent:")) {
                    if (lowerLine.contains("roblox") || lowerLine.contains("synapse") || 
                        lowerLine.contains("exploit") || lowerLine.contains("wave") ||
                        lowerLine.contains("solara") || lowerLine.contains("krnl") ||
                        lowerLine.contains("fluxus") || lowerLine.contains("httpclient") ||
                        lowerLine.contains("curl") || lowerLine.contains("httpget")
                    ) {
                        isRobloxExecutor = true
                    }
                }
                if (lowerLine.startsWith("roblox-place-id:") || 
                    lowerLine.startsWith("x-roblox-") || 
                    lowerLine.contains("roblox-session-id")
                ) {
                    isRobloxExecutor = true
                }
            }

            val responseBytes: ByteArray
            var statusLine = "HTTP/1.1 200 OK"
            var contentType = "text/plain"

            // Format: /raw/<slug> or /raw/<slug>?token=<token>
            val slugRaw = path.substringAfter("/raw/").substringBefore("?")
            val token = path.substringAfter("token=", "").substringBefore("&")

            if (!path.startsWith("/raw/")) {
                // Return a beautiful dynamic secure terminal landing webpage
                val html = """
                    <!DOCTYPE html>
                    <html>
                    <head>
                        <title>Aurora Guardian - Direct Gate</title>
                        <meta name="viewport" content="width=device-width, initial-scale=1.0">
                        <style>
                            body {
                                background-color: #0b0c10;
                                color: #c5c6c7;
                                font-family: 'Courier New', Courier, monospace;
                                margin: 0;
                                padding: 20px;
                                display: flex;
                                justify-content: center;
                                align-items: center;
                                height: 100vh;
                                text-align: center;
                            }
                            .card {
                                border: 1px solid #1f2833;
                                background-color: #1f283333;
                                border-radius: 12px;
                                padding: 30px;
                                max-width: 500px;
                                box-shadow: 0 0 20px rgba(102, 252, 241, 0.15);
                            }
                            h1 { color: #66fcf1; font-size: 20px; margin-bottom: 10px; }
                            p { font-size: 13px; line-height: 1.6; color: #86c232; }
                            .badge {
                                display: inline-block;
                                background-color: #66fcf1;
                                color: #0b0c10;
                                font-size: 11px;
                                font-weight: bold;
                                padding: 4px 8px;
                                border-radius: 4px;
                                margin-top: 15px;
                            }
                        </style>
                    </head>
                    <body>
                        <div class="card">
                            <h1>🛡️ AURORA SHIELD CDN GATEWAY</h1>
                            <p>[OK] Decentralised network tunnel is operating on port 8484.</p>
                            <p>Direct browser connections are locked. Script compilation downloads are limited exclusively to registered local Lua game executors.</p>
                            <div class="badge">SECURITY ACTIVE</div>
                        </div>
                    </body>
                    </html>
                """.trimIndent()
                responseBytes = html.toByteArray(Charsets.UTF_8)
                contentType = "text/html"
            } else {
                val slug = slugRaw.trim()
                val data = runBlocking(Dispatchers.IO) {
                    getPasteContent(slug)
                }

                if (data == null) {
                    responseBytes = "print('Aurora Protected Gate Error: Secured Paste of ID ($slug) was not found!')".toByteArray(Charsets.UTF_8)
                    statusLine = "HTTP/1.1 404 Not Found"
                } else {
                    val codeContent = data.first
                    val isBrowserBlockOn = data.second

                    val hasToken = token == "aurora" || token == "secured_bypass"

                    if (!isBrowserBlockOn || isRobloxExecutor || hasToken) {
                        // Access Granted! Roblox executor executing loadstring() or authentic key supplied
                        responseBytes = codeContent.toByteArray(Charsets.UTF_8)
                        onHit(slug, true)
                    } else {
                        // Access Intercepted! Chrome or standard User-agent reading raw script
                        val maskedCode = """
                            --[[
                                [!] SECURITY GUARD INTERCEPTED
                                [STATUS: ACCESS DENIED]
                                
                                The script developer has locked this Pastebin URL using Aurora dynamic browser blocking. 
                                Standard web browsers are strictly forbidden from viewing the raw source code.
                                
                                Execute this direct URL through your Roblox executor terminal (e.g. game:HttpGet):
                                loadstring(game:HttpGet("http://${getLocalIpAddress()}:8484/raw/$slug?token=aurora"))()
                            --]]
                            warn("Aurora Security Firewall: Blocked suspicious browser inspection!")
                        """.trimIndent()
                        responseBytes = maskedCode.toByteArray(Charsets.UTF_8)
                        onHit(slug, false)
                    }
                }
            }

            val out: OutputStream = socket.getOutputStream()
            val writer = PrintWriter(out)
            writer.println(statusLine)
            writer.println("Content-Type: $contentType; charset=UTF-8")
            writer.println("Content-Length: ${responseBytes.size}")
            writer.println("Connection: close")
            writer.println()
            writer.flush()

            out.write(responseBytes)
            out.flush()
            socket.close()
        } catch (e: Exception) {
            Log.e("SecurePasteServer", "Handling connection exception: ${e.message}")
        }
    }

    companion object {
        fun getLocalIpAddress(): String {
            try {
                val interfaces = Collections.list(NetworkInterface.getNetworkInterfaces())
                for (networkInterface in interfaces) {
                    val addresses = Collections.list(networkInterface.inetAddresses)
                    for (address in addresses) {
                        if (!address.isLoopbackAddress) {
                            val sAddr = address.hostAddress
                            val isIPv4 = sAddr.indexOf(':') < 0
                            if (isIPv4) {
                                return sAddr
                            }
                        }
                    }
                }
            } catch (ex: Exception) {
                ex.printStackTrace()
            }
            return "127.0.0.1"
        }
    }
}
