package com.sideproject.trip.common;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * 여행 항목 API의 공통 부모 (공통 BaseController)
 * 자식 컨트롤러가 @RequestMapping("/api/trips/{tripId}/flights")처럼 주소만 정하면
 * 아래 4개 API가 그 주소 밑에 그대로 생겨요.
 * - GET    .../          목록
 * - POST   .../          추가
 * - PUT    .../{id}      수정
 * - DELETE .../{id}      삭제
 */
public abstract class TripChildController<F extends TripChildForm<?>, R> {

    private final TripChildService<?, F, R> service;

    protected TripChildController(TripChildService<?, F, R> service) {
        this.service = service;
    }

    @GetMapping
    public List<R> list(@PathVariable Long tripId) {
        return service.list(tripId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public R create(@PathVariable Long tripId, @Valid @RequestBody F form) {
        return service.create(tripId, form);
    }

    @PutMapping("/{id}")
    public R update(@PathVariable Long tripId, @PathVariable Long id, @Valid @RequestBody F form) {
        return service.update(tripId, id, form);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long tripId, @PathVariable Long id) {
        service.delete(tripId, id);
    }
}
