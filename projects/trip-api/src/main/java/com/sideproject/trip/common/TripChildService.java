package com.sideproject.trip.common;

import com.sideproject.trip.trip.Trip;
import com.sideproject.trip.trip.TripRepository;
import java.util.List;
import java.util.function.Function;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * 여행 항목 CRUD의 공통 로직 (템플릿 역할)
 * 항공편 · 숙소 · 일정 · 준비물 · 지출 서비스가 이 클래스를 상속하고,
 * "새 엔티티 만드는 법"과 "응답으로 바꾸는 법"만 생성자로 넘겨줘요.
 *
 * @param <E> 엔티티  @param <F> 요청 DTO  @param <R> 응답 DTO
 */
@Transactional(readOnly = true)
public abstract class TripChildService<E extends TripChild, F extends TripChildForm<E>, R> {

    private final TripChildRepository<E> repository;
    private final TripRepository trips;
    private final Function<Trip, E> factory;
    private final Function<E, R> toResponse;

    protected TripChildService(TripChildRepository<E> repository, TripRepository trips,
            Function<Trip, E> factory, Function<E, R> toResponse) {
        this.repository = repository;
        this.trips = trips;
        this.factory = factory;
        this.toResponse = toResponse;
    }

    public List<R> list(Long tripId) {
        findTrip(tripId); // 없는 여행이면 빈 목록 대신 404
        return repository.findByTripIdOrderByIdAsc(tripId).stream()
                .map(toResponse)
                .toList();
    }

    @Transactional
    public R create(Long tripId, F form) {
        E entity = factory.apply(findTrip(tripId));
        form.applyTo(entity);
        return toResponse.apply(repository.save(entity));
    }

    /** 수정: 값만 바꾸면 트랜잭션이 끝날 때 JPA가 UPDATE를 실행해요. (변경 감지) */
    @Transactional
    public R update(Long tripId, Long id, F form) {
        E entity = findItem(tripId, id);
        form.applyTo(entity);
        return toResponse.apply(entity);
    }

    @Transactional
    public void delete(Long tripId, Long id) {
        repository.delete(findItem(tripId, id));
    }

    private Trip findTrip(Long tripId) {
        return trips.findById(tripId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "여행을 찾을 수 없어요: " + tripId));
    }

    private E findItem(Long tripId, Long id) {
        return repository.findByIdAndTripId(id, tripId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "항목을 찾을 수 없어요: " + id));
    }
}
