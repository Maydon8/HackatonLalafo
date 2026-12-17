package kg.lalafo.stay.calendar.infrastructure;

import jakarta.persistence.*;
import kg.lalafo.stay.calendar.domain.BlockType;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "date_block")
public class DateBlockEntity {
    @Id private UUID id;
    @Column(name = "listing_id") private UUID listingId;
    @Column(name = "start_date") private LocalDate startDate;
    @Column(name = "end_date") private LocalDate endDate;
    @Enumerated(EnumType.STRING) private BlockType type;
    private String note;

    protected DateBlockEntity() {}

    public DateBlockEntity(UUID id, UUID listingId, LocalDate startDate, LocalDate endDate, BlockType type, String note) {
        this.id = id; this.listingId = listingId; this.startDate = startDate;
        this.endDate = endDate; this.type = type; this.note = note;
    }

    public UUID getId() { return id; }
    public UUID getListingId() { return listingId; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public BlockType getType() { return type; }
    public String getNote() { return note; }
}
