package com.example.splitruner

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton

class MainActivity : AppCompatActivity() {

    private val milestoneViewModel: MilestoneViewModel by viewModels()
    private lateinit var milestoneAdapter: MilestoneAdapter
    private var tempImageUri: Uri? = null

    // Lançador para o seletor de imagens
    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            tempImageUri = it
            // Reabre o diálogo com a imagem selecionada para prévia
            showAddMilestoneDialog(true)
        }
    }

    private val overlayPermissionLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (Settings.canDrawOverlays(this)) {
            startFloatingService()
        } else {
            Toast.makeText(this, "Permissão de sobreposição é necessária.", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        setupRecyclerView()

        milestoneViewModel.allMilestones.observe(this) { milestones ->
            milestoneAdapter.setData(milestones ?: emptyList())
        }

        findViewById<Button>(R.id.btnStartRun).setOnClickListener {
            checkOverlayPermission()
        }

        findViewById<FloatingActionButton>(R.id.fabAddMilestone).setOnClickListener {
            tempImageUri = null // Limpa a imagem anterior antes de abrir o diálogo
            showAddMilestoneDialog()
        }
    }

    private fun setupRecyclerView() {
        milestoneAdapter = MilestoneAdapter { milestoneToDelete: Milestone ->
            milestoneViewModel.delete(milestoneToDelete)
        }
        findViewById<RecyclerView>(R.id.rvMilestones).apply {
            adapter = milestoneAdapter
            layoutManager = LinearLayoutManager(this@MainActivity)
        }
    }

    private fun showAddMilestoneDialog(isReopening: Boolean = false) {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_milestone, null)
        val nameEditText = dialogView.findViewById<EditText>(R.id.etMilestoneName)
        val attachButton = dialogView.findViewById<Button>(R.id.btnAttachImage)
        val imagePreview = dialogView.findViewById<ImageView>(R.id.ivImagePreview)

        val builder = AlertDialog.Builder(this)
            .setView(dialogView)
            .setPositiveButton("Salvar") { _, _ ->
                val name = nameEditText.text.toString()
                if (name.isNotBlank()) {
                    milestoneViewModel.insert(Milestone(name = name, imageUri = tempImageUri?.toString(), runId = 1)) // Usando 1 como ID de corrida temporário
                }
            }
            .setNegativeButton("Cancelar", null)

        val dialog = builder.create()

        attachButton.setOnClickListener {
            pickImageLauncher.launch("image/*")
            dialog.dismiss() // Fecha o diálogo atual para reabrir com a imagem
        }

        if (isReopening && tempImageUri != null) {
            imagePreview.setImageURI(tempImageUri)
            imagePreview.visibility = View.VISIBLE
        }

        dialog.show()
    }

    private fun checkOverlayPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
            overlayPermissionLauncher.launch(intent)
        } else {
            startFloatingService()
        }
    }

    private fun startFloatingService() {
        val milestones = milestoneViewModel.allMilestones.value
        if (milestones.isNullOrEmpty()) {
            Toast.makeText(this, "Adicione pelo menos um marco antes de iniciar.", Toast.LENGTH_SHORT).show()
            return
        }

        val intent = Intent(this, FloatingStopwatchService::class.java).apply {
            putParcelableArrayListExtra("MILESTONE_LIST", ArrayList(milestones))
        }
        ContextCompat.startForegroundService(this, intent)
    }
}