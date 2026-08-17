package com.example.ss3.service;

import com.example.ss3.model.DTO.CandidateExtraction;
import com.example.ss3.model.entity.Candidate;
import com.example.ss3.repository.CandidateRepository;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CandidateETLService {

    private final ChatModel chatModel;
    private final CandidateRepository repo;

    public CandidateETLService(@Qualifier("ollamaChatModel") ChatModel chatModel, CandidateRepository repo) {
        this.chatModel = chatModel;
        this.repo = repo;
    }

    // Ham nay khong danh dau @Transactional de tranh giu ket noi DB khi cho AI
    public void processResume(String resumeText) {
        // BƯỚC 1: EXTRACT & TRANSFORM (Goi AI)
        CandidateExtraction ketQuaAI = bocTachDuLieuBangAI(resumeText);

        // BƯỚC 2: VALIDATE (Kiem tra du lieu nghiep vu)
        kiemTraDuLieu(ketQuaAI);

        // BƯỚC 3: LOAD (Luu vao database)
        luuVaoDatabase(ketQuaAI);
    }

    private CandidateExtraction bocTachDuLieuBangAI(String cvText) {
        BeanOutputConverter<CandidateExtraction> converter = new BeanOutputConverter<>(CandidateExtraction.class);

        String cauLenh = "Hãy đọc CV sau và lấy ra thông tin ứng viên.\n"
                + "CV: " + cvText + "\n"
                + "Chỉ trả về JSON thuần, không dùng thẻ markdown.\n"
                + converter.getFormat();

        String ketQuaJson = chatModel.call(new Prompt(cauLenh)).getResult().getOutput().getText();

        // Convert chuoi JSON thanh Java Record
        return converter.convert(ketQuaJson);
    }

    private void kiemTraDuLieu(CandidateExtraction data) {
        // Kiem tra ten khong duoc de trong
        if (data.fullName() == null || data.fullName().trim().isEmpty()) {
            throw new RuntimeException("Lỗi: Không tìm thấy tên ứng viên trong CV!");
        }

        // Kiem tra email dung dinh dang co ban
        String regexEmail = "^[A-Za-z0-9+_.-]+@(.+)$";
        if (data.email() == null || !data.email().matches(regexEmail)) {
            throw new RuntimeException("Lỗi: Email không hợp lệ!");
        }

        // Kiem tra so nam kinh nghiem khong duoc am
        if (data.yearsExperience() < 0) {
            throw new RuntimeException("Lỗi: Số năm kinh nghiệm không thể nhỏ hơn 0!");
        }
    }

    // Buoc nay moi tuong tac voi DB nen moi can @Transactional
    @Transactional
    public void luuVaoDatabase(CandidateExtraction data) {
        Candidate ungVienEntity = new Candidate();
        ungVienEntity.setTenUngVien(data.fullName());
        ungVienEntity.setSoDienThoai(data.phone());
        ungVienEntity.setEmail(data.email());
        ungVienEntity.setSoNamKinhNghiem(data.yearsExperience());

        // Ghep danh sach ky nang thanh 1 chuoi cach nhau bang dau phay cho don gian
        String chuoiKyNang = "";
        if (data.skills() != null) {
            chuoiKyNang = String.join(", ", data.skills());
        }
        ungVienEntity.setCacKyNang(chuoiKyNang);

        repo.save(ungVienEntity);
    }
}