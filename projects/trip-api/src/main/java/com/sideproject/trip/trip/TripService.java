package com.sideproject.trip.trip;

import com.sideproject.trip.access.TripAccess;
import com.sideproject.trip.access.TripAccessRepository;
import com.sideproject.trip.access.TripAccessService;
import com.sideproject.trip.access.TripAccessService.Need;
import com.sideproject.trip.access.TripRole;
import com.sideproject.trip.auth.AppUserRepository;
import com.sideproject.trip.auth.CurrentUser;
import com.sideproject.trip.check.CheckItem;
import com.sideproject.trip.check.CheckItemRepository;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 여행 서비스
 * 권한: 목록 · 조회는 내가 들어가 있는 여행만, 수정은 주인 · 편집, 삭제는 주인만
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TripService {

    private final TripRepository repository;
    private final TripAccessRepository accessRepository;
    private final TripAccessService access;
    private final AppUserRepository users;
    private final CheckItemRepository checkItems;

    /** 내 여행 목록 (시작일 빠른 순, 날짜가 없으면 뒤로) */
    public List<TripResponse> findAll() {
        Long me = CurrentUser.id();
        // 여행마다 COUNT를 따로 하지 않고 한 번에 [여행 id → 인원]으로 받아요.
        Map<Long, Long> people = accessRepository.countPeopleOfMyTrips(me).stream()
                .collect(Collectors.toMap(r -> (Long) r[0], r -> (Long) r[1]));
        return accessRepository.findMine(me).stream()
                .map(a -> TripResponse.from(a.getTrip(), a.getRole(), people.getOrDefault(a.getTrip().getId(), 1L)))
                .toList();
    }

    public TripResponse find(Long id) {
        return response(access.check(id, Need.VIEW));
    }

    /**
     * 새 여행 추가 → 만든 사람이 주인(OWNER)
     * copyCheckFrom에 다른 여행 id를 주면 그 여행의 준비물을 체크 해제해서 복사해요. (내가 볼 수 있는 여행만)
     */
    @Transactional
    public TripResponse create(TripRequest request, Long copyCheckFrom) {
        Trip trip = Trip.create();
        request.applyTo(trip);
        repository.save(trip);
        // getReferenceById: SELECT 없이 id만 가진 대리 객체 (FK 값만 필요할 때)
        accessRepository.save(TripAccess.of(trip, users.getReferenceById(CurrentUser.id()), TripRole.OWNER));

        if (copyCheckFrom != null) {
            access.trip(copyCheckFrom, Need.VIEW);
            List<CheckItem> copies = checkItems.findByTripIdOrderByIdAsc(copyCheckFrom).stream()
                    .map(c -> CheckItem.copyOf(c, trip))
                    .toList();
            checkItems.saveAll(copies);
        }
        return TripResponse.from(trip, TripRole.OWNER, 1);
    }

    @Transactional
    public TripResponse update(Long id, TripRequest request) {
        TripAccess a = access.check(id, Need.EDIT);
        request.applyTo(a.getTrip());
        return response(a);
    }

    /** 여행을 지우면 항공편 · 숙소 · 일정 · 준비물 · 지출 · 권한은 DB의 ON DELETE CASCADE로 같이 지워져요. */
    @Transactional
    public void delete(Long id) {
        repository.delete(access.trip(id, Need.OWN));
    }

    private TripResponse response(TripAccess a) {
        return TripResponse.from(a.getTrip(), a.getRole(), accessRepository.countByTripId(a.getTrip().getId()));
    }
}
