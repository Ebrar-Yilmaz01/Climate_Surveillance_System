package at.qe.skeleton.controllers;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class SignalController {

    @PostMapping("/signal")
    public ResponseEntity<String> receiveSignal() {
        System.out.println("Signal angekommen!");
        return ResponseEntity.ok("OK");
    }
}
