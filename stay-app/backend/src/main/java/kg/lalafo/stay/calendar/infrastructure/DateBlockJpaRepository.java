package kg.lalafo.stay.calendar.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

interface DateBlockJpaRepository extends JpaRepository<DateBlockEntity, UUID> {
    @Query("select b from DateBlockEntity b where b.listingId = :lid and b.startDate < :to and :from < b.endDate order by b.startDate")
    List<DateBlockEntity> findOverlapping(@Param("lid") UUID listingId, @Param("from") LocalDate from, @Param("to") LocalDate to);

    void deleteByIdAndListingId(UUID id, UUID listingId);
}
