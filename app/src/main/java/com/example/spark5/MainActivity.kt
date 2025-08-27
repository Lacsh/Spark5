package com.example.spark5

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import java.io.OutputStream
import java.util.*

class MainActivity : AppCompatActivity() {

    private lateinit var statusText: TextView
    private lateinit var connectBtn: Button
    private lateinit var btnNorth: Button
    private lateinit var btnEast: Button
    private lateinit var btnSouth: Button
    private lateinit var btnWest: Button

    private lateinit var prefs: SharedPreferences
    private var bluetoothAdapter: BluetoothAdapter? = null
    private var selectedDevice: BluetoothDevice? = null
    private var bluetoothSocket: BluetoothSocket? = null
    private var outputStream: OutputStream? = null

    // UUID for HC-05 Serial Port Profile
    private val HC05_UUID: UUID =
        UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        prefs = getSharedPreferences("MyApp", MODE_PRIVATE)

        statusText = findViewById(R.id.statusText)
        connectBtn = findViewById(R.id.connectBtn)
        btnNorth = findViewById(R.id.btnNorth)
        btnEast = findViewById(R.id.btnEast)
        btnSouth = findViewById(R.id.btnSouth)
        btnWest = findViewById(R.id.btnWest)

        btnNorth.setOnClickListener { sendCommand("N") }
        btnEast.setOnClickListener { sendCommand("E") }
        btnSouth.setOnClickListener { sendCommand("S") }
        btnWest.setOnClickListener { sendCommand("W") }

        bluetoothAdapter = BluetoothAdapter.getDefaultAdapter()

        if (bluetoothAdapter == null) {
            Toast.makeText(this, "Bluetooth not supported", Toast.LENGTH_LONG).show()
            connectBtn.isEnabled = false
            return
        }

        // Request permissions for Android 12+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (checkSelfPermission(android.Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(android.Manifest.permission.BLUETOOTH_CONNECT), 1)
            }
        }

        connectBtn.setOnClickListener {
            if (bluetoothAdapter?.isEnabled == true) {

                // Permissions for Android < 12
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S &&
                    checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION), 2)
                    return@setOnClickListener
                }

                showPairedDevices()
            } else {
                Toast.makeText(this, "Please enable Bluetooth", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showPairedDevices() {
        val pairedDevices: Set<BluetoothDevice>? = bluetoothAdapter?.bondedDevices

        if (pairedDevices.isNullOrEmpty()) {
            Toast.makeText(this, "No paired devices found", Toast.LENGTH_SHORT).show()
            return
        }

        val deviceNames = pairedDevices.map { it.name ?: it.address }.toTypedArray()

        AlertDialog.Builder(this)
            .setTitle("Select Bluetooth Device")
            .setItems(deviceNames) { _, which ->
                selectedDevice = pairedDevices.elementAt(which)
                connectToDevice()
            }
            .show()
    }

    private fun connectToDevice() {
        if (selectedDevice == null) {
            Toast.makeText(this, "No device selected", Toast.LENGTH_SHORT).show()
            return
        }

        runOnUiThread {
            statusText.text = "Connecting..."
            statusText.setTextColor(getColor(android.R.color.holo_orange_dark))
            connectBtn.isEnabled = false
        }

        Thread {
            try {
                bluetoothAdapter?.cancelDiscovery()

                bluetoothSocket = selectedDevice?.createRfcommSocketToServiceRecord(HC05_UUID)
                bluetoothSocket?.connect()
                outputStream = bluetoothSocket?.outputStream

                runOnUiThread {
                    statusText.text = "Connected"
                    statusText.setTextColor(getColor(android.R.color.holo_green_dark))
                    Toast.makeText(this, "Connected successfully", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                e.printStackTrace()

                // 🔹 Fallback method
                try {
                    val method = selectedDevice?.javaClass
                        ?.getMethod("createRfcommSocket", Int::class.javaPrimitiveType)
                    bluetoothSocket = method?.invoke(selectedDevice, 1) as BluetoothSocket
                    bluetoothSocket?.connect()
                    outputStream = bluetoothSocket?.outputStream

                    runOnUiThread {
                        statusText.text = "Connected"
                        statusText.setTextColor(getColor(android.R.color.holo_green_dark))
                        Toast.makeText(this, "Connected successfully", Toast.LENGTH_SHORT).show()
                    }
                } catch (e2: Exception) {
                    e2.printStackTrace()
                    runOnUiThread {
                        statusText.text = "Disconnected"
                        statusText.setTextColor(getColor(android.R.color.holo_red_dark))
                        Toast.makeText(this, "Connection failed", Toast.LENGTH_SHORT).show()
                    }
                }
            } finally {
                runOnUiThread {
                    connectBtn.isEnabled = true
                }
            }
        }.start()
    }

    private fun sendCommand(command: String) {
        if (outputStream == null) {
            Toast.makeText(this, "Not connected!", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            outputStream?.write(command.toByteArray())
            Toast.makeText(this, "Sent: $command", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Failed to send", Toast.LENGTH_SHORT).show()
        }
    }
}
