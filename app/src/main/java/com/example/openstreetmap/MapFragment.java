package com.example.openstreetmap;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.fragment.app.Fragment;

import org.osmdroid.api.IMapController;
import org.osmdroid.config.Configuration;
import org.osmdroid.events.MapEventsReceiver;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.MapEventsOverlay;
import org.osmdroid.views.overlay.Marker;

import java.util.ArrayList;
import java.util.List;

public class MapFragment extends Fragment {

    private MapView mapView;
    private IMapController mapController;
    private final List<Marker> markers = new ArrayList<>();

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_map, container, false);

        mapView = view.findViewById(R.id.mapView);

        Configuration.getInstance().setUserAgentValue(requireContext().getPackageName());
        mapView.setTileSource(TileSourceFactory.MAPNIK);
        mapView.setMultiTouchControls(true);
        mapView.setBuiltInZoomControls(true);

        mapController = mapView.getController();
        mapController.setZoom(15.0);
        mapController.setCenter(new GeoPoint(-16.5000, -68.1500)); // La Paz, Bolivia

        setupMapEvents();

        return view;
    }

    private void setupMapEvents() {
        MapEventsReceiver receiver = new MapEventsReceiver() {
            @Override
            public boolean singleTapConfirmedHelper(GeoPoint p) {
                return false;
            }

            @Override
            public boolean longPressHelper(GeoPoint p) {
                addMarker(p.getLatitude(), p.getLongitude(), "Marcador " + (markers.size() + 1));
                Toast.makeText(getContext(), "Marcador agregado (mantener presionado)", Toast.LENGTH_SHORT).show();
                return true;
            }
        };
        mapView.getOverlays().add(0, new MapEventsOverlay(receiver));
    }

    public void showLocation(double lat, double lon, String title) {
        GeoPoint point = new GeoPoint(lat, lon);
        addMarker(lat, lon, title);
        mapController.setZoom(17.0);
        mapController.animateTo(point);
    }

    public void addMarker(double lat, double lon, String title) {
        GeoPoint point = new GeoPoint(lat, lon);
        Marker marker = new Marker(mapView);
        marker.setPosition(point);
        marker.setTitle(title);
        marker.setSnippet("Lat: " + String.format("%.4f", lat) + ", Lon: " + String.format("%.4f", lon));
        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);

        marker.setOnMarkerClickListener((clicked, mv) -> {
            if (clicked.isInfoWindowShown()) clicked.closeInfoWindow();
            else clicked.showInfoWindow();
            return true;
        });

        markers.add(marker);
        mapView.getOverlays().add(marker);
        mapView.invalidate();
    }

    public void clearAllMarkers() {
        for (Marker m : markers) {
            mapView.getOverlays().remove(m);
        }
        markers.clear();
        mapView.invalidate();
        Toast.makeText(getContext(), "Marcadores eliminados", Toast.LENGTH_SHORT).show();
    }

    public void removeLastMarker() {
        if (markers.isEmpty()) {
            Toast.makeText(getContext(), "No hay marcadores para eliminar", Toast.LENGTH_SHORT).show();
            return;
        }
        Marker last = markers.remove(markers.size() - 1);
        mapView.getOverlays().remove(last);
        mapView.invalidate();
        Toast.makeText(getContext(), "Último marcador eliminado", Toast.LENGTH_SHORT).show();
    }

    public void centerOnLastMarker() {
        if (markers.isEmpty()) {
            Toast.makeText(getContext(), "No hay marcadores para centrar", Toast.LENGTH_SHORT).show();
            return;
        }
        Marker last = markers.get(markers.size() - 1);
        GeoPoint pos = last.getPosition();
        mapController.animateTo(pos);
        mapController.setZoom(17.0);
        Toast.makeText(getContext(), "Centrado en el último marcador", Toast.LENGTH_SHORT).show();
    }

    @Override public void onResume() { super.onResume(); mapView.onResume(); }
    @Override public void onPause() { super.onPause(); mapView.onPause(); }
    @Override public void onDestroyView() { super.onDestroyView(); mapView.onDetach(); }
}
