package me.niteshh.locationtracker.reminder.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import me.niteshh.locationtracker.shared.audit.SoftDeletable;
import org.hibernate.annotations.SQLRestriction;
import org.hibernate.annotations.UuidGenerator;

/** One checklist line item ("Buy milk"), owned by a {@link Reminder} aggregate. */
@Entity
@Table(name = "reminder_items")
@SQLRestriction("deleted_at is null")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ReminderItem extends SoftDeletable {

    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    @ManyToOne
    @JoinColumn(name = "reminder_id", nullable = false)
    private Reminder reminder;

    @Column(nullable = false, length = 500)
    private String content;

    @Column(name = "is_done", nullable = false)
    private boolean done = false;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder = 0;

    public ReminderItem(Reminder reminder, String content, int sortOrder) {
        this.reminder = reminder;
        this.content = content;
        this.sortOrder = sortOrder;
    }
}
