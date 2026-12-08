package com.sideproject.budget.transaction;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor // final 필드를 받는 생성자를 Lombok이 만들어줘요. (생성자 주입)
@Transactional(readOnly = true) // 기본은 읽기 전용, 데이터를 바꾸는 메서드에만 따로 @Transactional
public class TransactionService {

    private final TransactionRepository repository;

    public List<TransactionResponse> findAll() {
        return repository.findAllByOrderByDateDescIdDesc().stream()
                .map(TransactionResponse::from)
                .toList();
    }

    @Transactional
    public TransactionResponse create(TransactionRequest request) {
        Transaction saved = repository.save(request.toEntity());
        return TransactionResponse.from(saved);
    }

    @Transactional
    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "내역을 찾을 수 없어요: " + id);
        }
        repository.deleteById(id);
    }
}
