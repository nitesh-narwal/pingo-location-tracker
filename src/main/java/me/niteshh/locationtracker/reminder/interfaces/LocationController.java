package me.niteshh.locationtracker.reminder.interfaces;

import java.util.List;
import me.niteshh.locationtracker.reminder.application.SearchLocationUseCase;
import me.niteshh.locationtracker.reminder.interfaces.dto.LocationSearchResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** See Section 10 -- GET /locations/search, a server-side Mapbox geocode proxy. */
@RestController
@RequestMapping("/api/v1/locations")
public class LocationController {

    private final SearchLocationUseCase searchLocationUseCase;

    public LocationController(SearchLocationUseCase searchLocationUseCase) {
        this.searchLocationUseCase = searchLocationUseCase;
    }

    @GetMapping("/search")
    public List<LocationSearchResponse> search(@RequestParam("q") String query) {
        return searchLocationUseCase.search(query).stream().map(LocationSearchResponse::from).toList();
    }
}
