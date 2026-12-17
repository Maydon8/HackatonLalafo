package kg.lalafo.stay.listing.infrastructure;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "listing")
public class ListingEntity {
    @Id private UUID id;
    private String title;
    private String city;
    private String district;
    private String address;
    private int capacity;
    @Column(name = "owner_contact") private String ownerContact;
    @Column(name = "property_type") private String propertyType;
    private int rooms;
    @Column(name = "has_wifi") private boolean hasWifi;
    @Column(name = "has_parking") private boolean hasParking;
    @Column(name = "has_ac") private boolean hasAc;
    @Column(name = "property_condition") private String condition;

    protected ListingEntity() {}

    public ListingEntity(UUID id, String title, String city, String district, String address, int capacity,
                         String ownerContact, String propertyType, int rooms, boolean hasWifi,
                         boolean hasParking, boolean hasAc, String condition) {
        this.id = id; this.title = title; this.city = city; this.district = district; this.address = address;
        this.capacity = capacity; this.ownerContact = ownerContact; this.propertyType = propertyType;
        this.rooms = rooms; this.hasWifi = hasWifi; this.hasParking = hasParking; this.hasAc = hasAc;
        this.condition = condition;
    }

    public UUID getId() { return id; }
    public String getTitle() { return title; }
    public String getCity() { return city; }
    public String getDistrict() { return district; }
    public String getAddress() { return address; }
    public int getCapacity() { return capacity; }
    public String getOwnerContact() { return ownerContact; }
    public String getPropertyType() { return propertyType; }
    public int getRooms() { return rooms; }
    public boolean isHasWifi() { return hasWifi; }
    public boolean isHasParking() { return hasParking; }
    public boolean isHasAc() { return hasAc; }
    public String getCondition() { return condition; }
}
