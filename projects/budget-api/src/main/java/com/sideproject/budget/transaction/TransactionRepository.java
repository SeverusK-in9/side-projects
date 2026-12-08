package com.sideproject.budget.transaction;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * DB 조회/저장을 맡는 리포지토리. MyBatis의 Mapper 인터페이스 자리예요.
 * 구현 클래스나 SQL 없이 인터페이스만 만들면 Spring Data JPA가 알아서 구현해줘요.
 * - save(), findById(), findAll(), deleteById() 같은 기본 기능은 JpaRepository에 이미 들어 있어요.
 */
public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    // 메서드 이름만 규칙대로 지으면 SQL이 자동으로 만들어져요.
    // → SELECT * FROM transactions ORDER BY transaction_date DESC, id DESC
    List<Transaction> findAllByOrderByDateDescIdDesc();
}
