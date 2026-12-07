package services;

import core.FileManager;
import models.JsonHelper;

/**
 * Nationwide Malaysia location search for onboarding Step 3.
 * Serves data/locations.txt (name|state|type) through a plain-array,
 * FOP-compliant in-memory dataset loaded by FileManager. No Collections.
 */
public class LocationService {

    private static final int MAX_RESULTS = 12;

    private final FileManager fm;

    public LocationService(FileManager fm) {
        this.fm = fm;
    }

    /**
     * Searches the Malaysia location dataset for the given query (case-insensitive,
     * matches name OR state; prefix matches ranked before substring matches).
     * An empty query returns the full dataset head so the UI can show a browse list.
     */
    public String search(String query) {
        String q = query == null ? "" : query.trim().toLowerCase();
        String[] names = new String[MAX_RESULTS];
        String[] states = new String[MAX_RESULTS];
        String[] types = new String[MAX_RESULTS];
        int count = 0;

        // Pass 1: prefix matches on the location name
        if (!q.isEmpty()) {
            for (int i = 0; i < fm.locationCount && count < MAX_RESULTS; i++) {
                String name = fm.locationNames[i];
                if (name.toLowerCase().startsWith(q)) {
                    names[count] = name;
                    states[count] = fm.locationStates[i];
                    types[count] = fm.locationTypes[i];
                    count++;
                }
            }
        }
        // Pass 2: substring matches on name or state (skips already-added entries)
        for (int i = 0; i < fm.locationCount && count < MAX_RESULTS; i++) {
            String name = fm.locationNames[i];
            String state = fm.locationStates[i];
            boolean already = false;
            for (int j = 0; j < count; j++) {
                if (names[j].equalsIgnoreCase(name) && states[j].equalsIgnoreCase(state)) {
                    already = true;
                    break;
                }
            }
            if (already) continue;
            boolean hit = q.isEmpty()
                    || name.toLowerCase().contains(q)
                    || state.toLowerCase().contains(q);
            if (hit) {
                names[count] = name;
                states[count] = state;
                types[count] = fm.locationTypes[i];
                count++;
            }
        }

        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < count; i++) {
            if (i > 0) sb.append(",");
            sb.append("{")
              .append("\"name\":").append(JsonHelper.jsonStr(names[i])).append(",")
              .append("\"state\":").append(JsonHelper.jsonStr(states[i])).append(",")
              .append("\"type\":").append(JsonHelper.jsonStr(types[i]))
              .append("}");
        }
        sb.append("]");
        return sb.toString();
    }
}
