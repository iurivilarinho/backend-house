package com.br.casa.response;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Resumo de uso e consumo estimado de um dispositivo em um periodo.")
public class DeviceUsageResponse {

	@Schema(description = "Identificador do dispositivo.", example = "1")
	private final Long deviceId;

	@Schema(description = "Inicio do periodo (ISO).")
	private final LocalDateTime from;

	@Schema(description = "Fim do periodo (ISO).")
	private final LocalDateTime to;

	@Schema(description = "Potencia cadastrada no dispositivo em Watts. Quando nulo nao e possivel calcular kWh.")
	private final Integer powerWatts;

	@Schema(description = "Tempo total ligado no periodo em segundos.")
	private final long secondsOn;

	@Schema(description = "Quantos ciclos liga/desliga ocorreram no periodo.")
	private final int cycles;

	@Schema(description = "Energia estimada consumida no periodo em kWh. Nulo quando powerWatts nao esta cadastrado.")
	private final Double kWh;

	@Schema(description = "Detalhamento por dia.")
	private final List<DailyEntry> daily;

	public DeviceUsageResponse(Long deviceId, LocalDateTime from, LocalDateTime to, Integer powerWatts, long secondsOn,
			int cycles, Double kWh, List<DailyEntry> daily) {
		this.deviceId = deviceId;
		this.from = from;
		this.to = to;
		this.powerWatts = powerWatts;
		this.secondsOn = secondsOn;
		this.cycles = cycles;
		this.kWh = kWh;
		this.daily = daily;
	}

	public Long getDeviceId() {
		return deviceId;
	}

	public LocalDateTime getFrom() {
		return from;
	}

	public LocalDateTime getTo() {
		return to;
	}

	public Integer getPowerWatts() {
		return powerWatts;
	}

	public long getSecondsOn() {
		return secondsOn;
	}

	public int getCycles() {
		return cycles;
	}

	@JsonProperty("kWh")
	public Double getKWh() {
		return kWh;
	}

	public List<DailyEntry> getDaily() {
		return daily;
	}

	@Schema(description = "Entrada do breakdown diario.")
	public static class DailyEntry {

		@Schema(description = "Data do dia (YYYY-MM-DD).")
		private final LocalDate date;

		@Schema(description = "Tempo ligado nesse dia em segundos.")
		private final long secondsOn;

		@Schema(description = "Energia estimada nesse dia em kWh. Nulo quando powerWatts nao esta cadastrado.")
		private final Double kWh;

		public DailyEntry(LocalDate date, long secondsOn, Double kWh) {
			this.date = date;
			this.secondsOn = secondsOn;
			this.kWh = kWh;
		}

		public LocalDate getDate() {
			return date;
		}

		public long getSecondsOn() {
			return secondsOn;
		}

		@JsonProperty("kWh")
		public Double getKWh() {
			return kWh;
		}
	}
}
