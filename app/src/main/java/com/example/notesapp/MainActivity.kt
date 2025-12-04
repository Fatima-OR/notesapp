package com.example.notesapp

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.notesapp.databinding.ActivityMainBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var notesAdapter: NotesAdapter
    private val notesList = mutableListOf<Note>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        // Check if user is logged in
        if (auth.currentUser == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        setupRecyclerView()
        setupListeners()
        listenToNotes()
    }

    private fun setupRecyclerView() {
        notesAdapter = NotesAdapter(notesList) { note ->
            deleteNote(note)
        }
        binding.notesRecyclerView.layoutManager = LinearLayoutManager(this)
        binding.notesRecyclerView.adapter = notesAdapter
    }

    private fun setupListeners() {
        binding.logoutButton.setOnClickListener {
            auth.signOut()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }

        binding.addNoteButton.setOnClickListener {
            val content = binding.noteEditText.text.toString()
            if (content.isNotEmpty()) {
                addNote(content)
                binding.noteEditText.text.clear()
            } else {
                Toast.makeText(this, "Note cannot be empty", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun addNote(content: String) {
        val userId = auth.currentUser?.uid ?: return
        val note = hashMapOf(
            "content" to content,
            "userId" to userId,
            "timestamp" to System.currentTimeMillis()
        )

        db.collection("notes")
            .add(note)
            .addOnSuccessListener {
                Toast.makeText(this, "Note added", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Error adding note: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun deleteNote(note: Note) {
        db.collection("notes").document(note.id)
            .delete()
            .addOnSuccessListener {
                Toast.makeText(this, "Note deleted", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Error deleting note: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun listenToNotes() {
        val userId = auth.currentUser?.uid ?: return

        db.collection("notes")
            .whereEqualTo("userId", userId)
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshots, e ->
                if (e != null) {
                    Log.w("MainActivity", "Listen failed.", e)
                    return@addSnapshotListener
                }

                if (snapshots != null) {
                    val newNotes = snapshots.documents.mapNotNull { doc ->
                        val note = doc.toObject(Note::class.java)
                        note?.id = doc.id
                        note
                    }
                    notesAdapter.updateNotes(newNotes)
                }
            }
    }
}