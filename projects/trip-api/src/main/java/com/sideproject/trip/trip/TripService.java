package com.sideproject.trip.trip;

import com.sideproject.trip.check.CheckItem;
import com.sideproject.trip.check.CheckItemRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TripService {

    private final TripRepository repository;
    private final CheckItemRepository checkItems;

    public List<TripResponse> findAll() {
        return repository.findAllByOrderByStartAscIdAsc().stream()
                .map(TripResponse::from)
                .toList();
    }

    public TripResponse find(Long id) {
        return TripResponse.from(findTrip(id));
    }

    /**
     * 새 여행 추가
     * copyCheckFrom에 다른 여행 id를 주면 그 여행의 준비물을 체크 해제해서 복사해요.
     */
    @Transactional
    public TripResponse create(TripRequest request, Long copyCheckFrom) {
        Trip trip = Trip.create();
        request.applyTo(trip);
        repository.save(trip);

        if (copyCheckFrom != null) {
            findTrip(copyCheckFrom); // 없는 여행이면 404
            List<CheckItem> copies = checkItems.findByTripIdOrderByIdAsc(copyCheckFrom).stream()
                    .map(c -> CheckItem.copyOf(c, trip))
                    .toList();
            checkItems.saveAll(copies);
        }
        return TripResponse.from(trip);
    }

    @Transactional
    public TripResponse update(Long id, TripRequest request) {
        Trip trip = findTrip(id);
        request.applyTo(trip);
        return TripResponse.from(trip);
    }

    /** 여행을 지우면 항공편 · 숙소 · 일정 · 준비물 · 지출은 DB의 ON DELETE CASCADE로 같이 지워져요. */
    @Transactional
    public void delete(Long id) {
        repository.delete(findTrip(id));
    }

    private Trip findTrip(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "여행을 찾을 수 없어요: " + id));
    }
}
