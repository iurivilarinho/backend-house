package com.br.casa.models;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "schedules", indexes = {
		@Index(name = "idx_schedule_device", columnList = "fk_Id_Device"),
		@Index(name = "idx_schedule_active", columnList = "active")
})
@Schema(name = "Schedule", description = "Rotina automatica que aciona um dispositivo em horarios programados.")
public class Schedule {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Schema(description = "Identificador unico da rotina.", example = "1")
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "fk_Id_Device", nullable = false,
			foreignKey = @ForeignKey(name = "FK_FROM_TBSCHEDULE_FOR_TBDEVICE"))
	@Schema(description = "Dispositivo controlado pela rotina.")
	private Device device;

	@Column(name = "name", length = 100, nullable = false)
	@Schema(description = "Nome amigavel.", example = "Acende sala ao anoitecer")
	private String name;

	@Enumerated(EnumType.STRING)
	@Column(name = "action", length = 20, nullable = false)
	@Schema(description = "Acao a executar.")
	private ScheduleAction action;

	@Column(name = "trigger_time", nullable = false)
	@Schema(description = "Hora do dia (HH:mm) que a rotina dispara.")
	private LocalTime triggerTime;

	@ElementCollection(targetClass = DayOfWeek.class, fetch = FetchType.EAGER)
	@CollectionTable(name = "schedule_days",
			joinColumns = @JoinColumn(name = "fk_Id_Schedule",
					foreignKey = @ForeignKey(name = "FK_FROM_TBSCHEDULEDAY_FOR_TBSCHEDULE")))
	@Column(name = "day_of_week", length = 10, nullable = false)
	@Enumerated(EnumType.STRING)
	@Schema(description = "Dias da semana em que a rotina e elegivel para disparar.")
	private Set<DayOfWeek> daysOfWeek = new HashSet<>();

	@Column(name = "start_date")
	@Schema(description = "Data a partir da qual a rotina vale. Nulo = sem inicio definido.")
	private LocalDate startDate;

	@Column(name = "end_date")
	@Schema(description = "Data final da rotina. Nulo = indeterminado.")
	private LocalDate endDate;

	@Column(name = "active", nullable = false)
	@Schema(description = "Permite desabilitar a rotina sem deletar.")
	private boolean active;

	@Column(name = "last_triggered_at")
	@Schema(description = "Ultima vez que a rotina disparou.")
	private LocalDateTime lastTriggeredAt;

	@Column(name = "created_at", updatable = false, nullable = false)
	private LocalDateTime createdAt;

	@Column(name = "updated_at", nullable = false)
	private LocalDateTime updatedAt;

	public Schedule() {
	}

	public Schedule(Device device, String name, ScheduleAction action, LocalTime triggerTime,
			Set<DayOfWeek> daysOfWeek, LocalDate startDate, LocalDate endDate, boolean active) {
		this.device = device;
		this.name = name;
		this.action = action;
		this.triggerTime = triggerTime;
		this.daysOfWeek = daysOfWeek == null || daysOfWeek.isEmpty()
				? EnumSet.allOf(DayOfWeek.class)
				: EnumSet.copyOf(daysOfWeek);
		this.startDate = startDate;
		this.endDate = endDate;
		this.active = active;
	}

	@PrePersist
	private void prePersist() {
		LocalDateTime now = LocalDateTime.now();
		this.createdAt = now;
		this.updatedAt = now;
	}

	@PreUpdate
	private void preUpdate() {
		this.updatedAt = LocalDateTime.now();
	}

	public boolean isEligibleFor(LocalDate date) {
		if (startDate != null && date.isBefore(startDate)) {
			return false;
		}
		if (endDate != null && date.isAfter(endDate)) {
			return false;
		}
		return daysOfWeek.contains(date.getDayOfWeek());
	}

	public Long getId() {
		return id;
	}

	public Device getDevice() {
		return device;
	}

	public void setDevice(Device device) {
		this.device = device;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public ScheduleAction getAction() {
		return action;
	}

	public void setAction(ScheduleAction action) {
		this.action = action;
	}

	public LocalTime getTriggerTime() {
		return triggerTime;
	}

	public void setTriggerTime(LocalTime triggerTime) {
		this.triggerTime = triggerTime;
	}

	public Set<DayOfWeek> getDaysOfWeek() {
		return daysOfWeek;
	}

	public void setDaysOfWeek(Set<DayOfWeek> daysOfWeek) {
		this.daysOfWeek = daysOfWeek == null ? new HashSet<>() : new HashSet<>(daysOfWeek);
	}

	public LocalDate getStartDate() {
		return startDate;
	}

	public void setStartDate(LocalDate startDate) {
		this.startDate = startDate;
	}

	public LocalDate getEndDate() {
		return endDate;
	}

	public void setEndDate(LocalDate endDate) {
		this.endDate = endDate;
	}

	public boolean isActive() {
		return active;
	}

	public void setActive(boolean active) {
		this.active = active;
	}

	public LocalDateTime getLastTriggeredAt() {
		return lastTriggeredAt;
	}

	public void setLastTriggeredAt(LocalDateTime lastTriggeredAt) {
		this.lastTriggeredAt = lastTriggeredAt;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public LocalDateTime getUpdatedAt() {
		return updatedAt;
	}

	@Override
	public boolean equals(Object other) {
		if (this == other) return true;
		if (!(other instanceof Schedule)) return false;
		Schedule s = (Schedule) other;
		return this.id != null && this.id.equals(s.id);
	}

	@Override
	public int hashCode() {
		return getClass().hashCode();
	}
}
