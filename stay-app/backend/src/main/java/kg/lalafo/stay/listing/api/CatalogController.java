package kg.lalafo.stay.listing.api;

import kg.lalafo.stay.listing.domain.Catalog;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/catalog")
public class CatalogController {
    @GetMapping public Map<String, Object> get() { return Catalog.asMap(); }
}
