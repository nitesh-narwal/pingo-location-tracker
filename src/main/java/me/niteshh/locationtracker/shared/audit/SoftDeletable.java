package me.niteshh.locationtracker.shared.audit;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

/**
 * Extends {@link Auditable} with a nullable deleted_at timestamp. Concrete
 * entities that support soft delete (users, reminders, reminder_items) also
 * carry {@code @SQLRestriction("deleted_at is null")} so normal queries
 * transparently exclude deleted rows -- see Section 5.2.
 */
@Getter
@Setter
@MappedSuperclass
public abstract class SoftDeletable extends Auditable {

    @Column(name = "deleted_at")
    private Instant deletedAt;

    public boolean isDeleted() {
        return deletedAt != null;
    }

    public void markDeleted() {
        this.deletedAt = Instant.now();
    }
}
