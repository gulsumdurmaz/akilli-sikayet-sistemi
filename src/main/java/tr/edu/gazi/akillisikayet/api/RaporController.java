package tr.edu.gazi.akillisikayet.api;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import tr.edu.gazi.akillisikayet.domain.RaporModelleri.BirimRaporu;
import tr.edu.gazi.akillisikayet.domain.RaporModelleri.YogunlukRaporu;
import tr.edu.gazi.akillisikayet.service.SikayetService;

@RestController
@RequestMapping("/api/raporlar")
public class RaporController {

    private final SikayetService service;

    public RaporController(SikayetService service) {
        this.service = service;
    }

    @GetMapping("/birim")
    public List<BirimRaporu> birimRaporu() {
        return service.getBirimRaporu();
    }

    @GetMapping("/yogunluk")
    public List<YogunlukRaporu> yogunlukRaporu() {
        return service.getYogunlukRaporu();
    }
}