package com.br.casa.response;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Set;
import java.util.TreeSet;

import com.br.casa.models.Schedule;
import com.br.casa.models.ScheduleAction;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Retorno completo de uma rotina.")
public class ScheduleResponse {

	@Schema(description = "Identificador da rotina.", example = "1")
	private final Long id;

	@Schema(description = "Identificador do dispositivo.", example = "1")
	private final Long deviceId;

	@Schema(description = "Identificador da casa.", example = "1")
	private final Long houseId;

	@Schema(description = "Nome amigavel.")
	private final String name;

	@Schema(description = "Acao a executar.")
	private final ScheduleAction action;

	@Schema(description = "Hora do disparo.")
	private final LocalTime triggerTime;

	@Schema(description = "Dias da semana em que a rotina dispara.")
	private final Set<DayOfWeek> daysOfWeek;

	@Schema(description = "Data inicial.")
	private final LocalDate startDate;

	@Schema(description = "Data final.")
	private final LocalDate endDate;

	@Schema(description = "Se a rotina esta ativa.")
	private final boolean active;

	@Schema(description = "Ultima vez que disparou.")
	private final LocalDateTime lastTriggeredAt;

	public ScheduleResponse(Schedule schedule) {
		this.id = schedule.getId();
		this.deviceId = schedule.getDevice().getId();
		this.houseId = schedule.getDevice().getHouse().getId();
		this.name = schedule.getName();
		this.action = schedule.getAction();
		this.triggerTime = schedule.getTriggerTime();
		this.daysOfWeek = new TreeSet<>(schedule.getDaysOfWeek());
		this.startDate = schedule.getStartDate();
		this.endDate = schedule.getEndDate();
		this.active = schedule.isActive();
		this.lastTriggeredAt = schedule.getLastTriggeredAt();
	}

	public Long getId() { return id; }
	public Long getDeviceId() { return deviceId; }
	public Long getHouseId() { return houseId; }
	public String getName() { return name; }
	public ScheduleAction getAction() { return action; }
	public LocalTime getTriggerTime() { return triggerTime; }
	public Set<DayOfWeek> getDaysOfWeek() { return daysOfWeek; }
	public LocalDate getStartDate() { return startDate; }
	public LocalDate getEndDate() { return endDate; }
	public boolean isActive() { return active; }
	public LocalDateTime getLastTriggeredAt() { return lastTriggeredAt; }
}
