package com.example.taskflow;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;

public class ApiService {

    private static final String API_URL =
            "https://jsonplaceholder.typicode.com/todos?_limit=5";

    public static ArrayList<Task> getTasks() throws Exception {

        ArrayList<Task> tasks = new ArrayList<>();

        URL url = new URL(API_URL);

        HttpURLConnection connection =
                (HttpURLConnection) url.openConnection();

        try {

            connection.setRequestMethod("GET");
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(10000);

            int responseCode = connection.getResponseCode();

            if (responseCode != HttpURLConnection.HTTP_OK) {
                throw new IOException("Erreur HTTP : " + responseCode);
            }

            StringBuilder response = new StringBuilder();

            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(
                            connection.getInputStream(), "UTF-8"))) {

                String line;

                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
            }

            JSONArray jsonArray =
                    new JSONArray(response.toString());

            for (int i = 0; i < jsonArray.length(); i++) {

                JSONObject object = jsonArray.getJSONObject(i);

                String title = object.getString("title");

                boolean completed =
                        object.getBoolean("completed");

                String status = completed ? "DONE" : "TODO";

                Task task = new Task(
                        title,
                        status,
                        "MEDIUM",
                        "Non définie"
                );

                tasks.add(task);
            }

            return tasks;

        } finally {

            connection.disconnect();
        }
    }
}
