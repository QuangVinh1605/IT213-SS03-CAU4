package com.example.ss3.aiController;

import com.example.ss3.service.CandidateETLService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("api/v1/cv")
public class CvController {

    private final CandidateETLService etlService;

    public CvController(CandidateETLService etlService) {
        this.etlService = etlService;
    }

    @PostMapping("/process")
    public String processCv(@RequestBody String cvText) {
        etlService.processResume(cvText);
        return "Đã xử lý và lưu CV thành công!";
    }
}
