package com.example.taskflow;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import java.util.ArrayList;

public class ProjectsActivity extends AppCompatActivity {
    private ListView listViewProjects;
    private ArrayList<String> projectList;
    private ArrayAdapter<String> adapter;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_projects);
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        Button btnBack = findViewById(R.id.btnBack);
        btnBack.setOnClickListener(v -> {
            finish();
        });
        // 2. Initialiser la ListView et les données fictives
        listViewProjects = findViewById(R.id.listViewProjects);
        projectList = new ArrayList<>();
        projectList.add("1. Refonte Application Mobile");
        projectList.add("2. Migration Cloud & Serveurs");
        projectList.add("3. Intégration Moteur IA");
        // 3. ArrayAdapter standard Android
        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, projectList);
        listViewProjects.setAdapter(adapter);
        // 4. Clic sur un projet -> navigation vers TasksActivity avec Intent
        listViewProjects.setOnItemClickListener((parent, view, position, id) -> {
            String selectedProject = projectList.get(position);
            Intent intent = new Intent(ProjectsActivity.this, TasksActivity.class);
            intent.putExtra("PROJECT_NAME", selectedProject);
            startActivity(intent);
        });
    }

    // --- MENU D'OPTIONS ---
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_projects, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_add) {
            // Exemple simple d'ajout fictif pour démontrer notifyDataSetChanged()
            projectList.add((projectList.size() + 1) + ". Nouveau Projet");
            adapter.notifyDataSetChanged();
            Toast.makeText(this, "Projet ajouté !", Toast.LENGTH_SHORT).show();
            return true;
        } else if (item.getItemId() == R.id.action_about) {
            // AlertDialog (exigence 5)
            new AlertDialog.Builder(this)
                    .setTitle("À propos")
                    .setMessage("TaskFlow v1.0\nApplication de gestion de projets et tâches.")
                    .setPositiveButton("OK", null)
                    .show();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}