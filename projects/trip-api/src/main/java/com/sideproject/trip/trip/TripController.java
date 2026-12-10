package com.sideproject.trip.trip;

import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * 여행 API
 * - GET    /api/trips                       여행 목록
 * - GET    /api/trips/{id}                  여행 한 건
 * - POST   /api/trips?copyCheckFrom={id}    여행 추가 (준비물 복사는 선택)
 * - PUT    /api/trips/{id}                  여행 수정
 * - DELETE /api/trips/{id}                  여행 삭제 (딸린 항목까지)
 *
 * 여행에 딸린 항목은 /api/trips/{tripId}/flights · hotels · items · check · expenses
 */
@RestController
@RequestMapping("/api/trips")
@RequiredArgsConstructor
public class TripController {

    private final TripService service;

    @GetMapping
    public List<TripResponse> list() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public TripResponse get(@PathVariable Long id) {
        return service.find(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TripResponse create(@Valid @RequestBody TripRequest request,
            @RequestParam(required = false) Long copyCheckFrom) {
        return service.create(request, copyCheckFrom);
    }

    @PutMapping("/{id}")
    public TripResponse update(@PathVariable Long id, @Valid @RequestBody TripRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
