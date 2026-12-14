package me.niteshh.locationtracker.reminder.application;

import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class SearchLocationUseCase {

    private final LocationSearchPort locationSearchPort;

    public SearchLocationUseCase(LocationSearchPort locationSearchPort) {
        this.locationSearchPort = locationSearchPort;
    }

    public List<LocationSearchResult> search(String query) {
        if (query == null || query.isBlank()) {
            return List.of();
        }
        return locationSearchPort.search(query.length() > 200 ? query.substring(0, 200) : query);
    }
}
