package com.example.openstreetmap;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.fragment.app.Fragment;

import com.google.gson.Gson;
import com.google.gson.annotations.SerializedName;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;

public class FormFragment extends Fragment {

    private EditText editAddress;
    private Button btnSearch;
    private Button btnClearMarkers;
    private Button btnRemoveLast;
    private Button btnCenterMarkers;
    private ProgressBar progressBar;

    static class NominatimResult {
        @SerializedName("lat") String latitude;
        @SerializedName("lon") String longitude;
        @SerializedName("display_name") String displayName;
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_form, container, false);

        editAddress     = view.findViewById(R.id.editAddress);
        btnSearch       = view.findViewById(R.id.btnSearch);
        btnClearMarkers = view.findViewById(R.id.btnClearMarkers);
        btnRemoveLast   = view.findViewById(R.id.btnRemoveLast);
        btnCenterMarkers= view.findViewById(R.id.btnCenterMarkers);
        progressBar     = view.findViewById(R.id.progressBar);

        btnSearch.setOnClickListener(v -> searchLocation());
        btnClearMarkers.setOnClickListener(v -> clearAllMarkers());
        btnRemoveLast.setOnClickListener(v -> removeLastMarker());
        btnCenterMarkers.setOnClickListener(v -> centerOnLastMarker());

        return view;
    }

    private MapFragment map() {
        return (MapFragment) getParentFragmentManager().findFragmentById(R.id.map_container);
    }

    private void searchLocation() {
        String locationName = editAddress.getText().toString().trim();
        if (locationName.isEmpty()) {
            editAddress.setError("Escribí una dirección");
            return;
        }

        showLoading(true);

        new Thread(() -> {
            HttpURLConnection conn = null;
            BufferedReader reader = null;

            try {
                String encoded = URLEncoder.encode(locationName, "UTF-8");
                String urlString = "https://nominatim.openstreetmap.org/search?q=" + encoded + "&format=json&limit=1";

                URL url = new URL(urlString);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestProperty("User-Agent", "MyAndroidApp/1.0");
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(10000);

                int responseCode = conn.getResponseCode();
                if (responseCode != HttpURLConnection.HTTP_OK)
                    throw new Exception("Error en la respuesta del servidor");

                reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) response.append(line);

                Gson gson = new Gson();
                NominatimResult[] results = gson.fromJson(response.toString(), NominatimResult[].class);

                requireActivity().runOnUiThread(() -> {
                    showLoading(false);
                    if (results != null && results.length > 0) {
                        double lat = Double.parseDouble(results[0].latitude);
                        double lon = Double.parseDouble(results[0].longitude);
                        MapFragment mf = map();
                        if (mf != null) {
                            mf.showLocation(lat, lon, locationName);
                            Toast.makeText(getContext(), "Ubicación encontrada", Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        Toast.makeText(getContext(), "No se encontró la dirección", Toast.LENGTH_SHORT).show();
                    }
                });
            } catch (Exception e) {
                e.printStackTrace();
                requireActivity().runOnUiThread(() -> {
                    showLoading(false);
                    Toast.makeText(getContext(), "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
            } finally {
                try { if (reader != null) reader.close(); } catch (Exception ignored) {}
                if (conn != null) conn.disconnect();
            }
        }).start();
    }

    private void clearAllMarkers() {
        MapFragment mf = map();
        if (mf != null) mf.clearAllMarkers();
    }

    private void removeLastMarker() {
        MapFragment mf = map();
        if (mf != null) mf.removeLastMarker();
    }

    private void centerOnLastMarker() {
        MapFragment mf = map();
        if (mf != null) mf.centerOnLastMarker();
    }

    private void showLoading(boolean isLoading) {
        requireActivity().runOnUiThread(() -> {
            progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
            btnSearch.setEnabled(!isLoading);
            editAddress.setEnabled(!isLoading);
        });
    }
}
