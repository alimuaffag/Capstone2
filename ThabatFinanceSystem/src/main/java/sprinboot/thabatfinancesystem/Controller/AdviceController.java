package sprinboot.thabatfinancesystem.Controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import sprinboot.thabatfinancesystem.Service.AdviceService;

@RestController
@RequestMapping("/api/v1/advice")
@RequiredArgsConstructor
public class AdviceController {

    private final AdviceService adviceService;


    @GetMapping("/tips/{userId}")
    public ResponseEntity<String> getAdvice(@PathVariable Integer userId) {
        String advice = adviceService.getSimpleAdviceText(userId);
        return ResponseEntity.ok(advice); // plain text bullets
    }

    @GetMapping("/forecast-next-month/{userId}")
    public ResponseEntity<String> getNextMonthForecastCard(@PathVariable Integer userId) {
        return ResponseEntity.ok(adviceService.getNextMonthForecastCard(userId));
    }

}
