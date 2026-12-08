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

    /**
     * 수정: 조회한 엔티티의 값만 바꾸고 save()는 부르지 않아요.
     * MyBatis라면 UPDATE 쿼리를 직접 썼겠지만, JPA는 트랜잭션이 끝날 때
     * 처음 조회한 값과 비교해서 바뀐 컬럼으로 UPDATE를 알아서 실행해요. (변경 감지, dirty checking)
     */
    @Transactional
    public TransactionResponse update(Long id, TransactionRequest request) {
        Transaction transaction = repository.findById(id)
                .orElseThrow(() -> notFound(id));
        request.applyTo(transaction);
        return TransactionResponse.from(transaction);
    }

    @Transactional
    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw notFound(id);
        }
        repository.deleteById(id);
    }

    private ResponseStatusException notFound(Long id) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "내역을 찾을 수 없어요: " + id);
    }
}
