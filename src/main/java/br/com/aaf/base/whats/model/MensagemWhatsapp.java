package br.com.aaf.base.whats.model;

import java.io.Serializable;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public class MensagemWhatsapp implements Serializable{

	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;

	private String id;
	
	private String type;
	
	private boolean owner;
	
	private String eventType;
	
	private String finalText;
	
	private String text;
	
	private String data; 
	
	private String timestamp; //para mensagens normais
	
	private String created; // para mensagens de template

	private boolean primeiro;
	
	public String getId() {
		return id;
	}

	public void setId(String id) {
		this.id = id;
	}


	public String getType() {
		return type;
	}


	public void setType(String type) {
		this.type = type;
	}


	public String getEventType() {
		return eventType;
	}


	public void setEventType(String eventType) {
		this.eventType = eventType;
	}


	public String getText() {
		if ("broadcastMessage".equalsIgnoreCase(getEventType())) {
			return finalText;
		} else if (!"ticket".equalsIgnoreCase(getEventType())) {
			return text;
		}
		
		return text;
	}


	public void setText(String text) {
		this.text = text;
	}


	public String getData() {
		return data;
	}


	public void setData(String data) {
		this.data = data;
	}


	public String getTimestamp() {
		return timestamp == null?"0":timestamp;
	}


	public void setTimestamp(String timestamp) {
		this.timestamp = timestamp;
	}


	public String getCreated() {
		return created;
	}


	public void setCreated(String created) {
		this.created = created;
	}

	public String getFinalText() {
		return finalText;
	}

	public void setFinalText(String finalText) {
		this.finalText = finalText;
	}

	public boolean isOwner() {
		return owner;
	}

	public void setOwner(boolean owner) {
		this.owner = owner;
	}

	public boolean isPrimeiro() {
		return primeiro;
	}

	public void setPrimeiro(boolean primeiro) {
		this.primeiro = primeiro;
	}

	public boolean isTicket() {
		return "ticket".equalsIgnoreCase(eventType);
	}

	public boolean isImagem() {
		return "image".equalsIgnoreCase(type);
	}

	public boolean isAudio() {
		return "audio".equalsIgnoreCase(type) || "voice".equalsIgnoreCase(type) || "ptt".equalsIgnoreCase(type);
	}

	public boolean isVideo() {
		return "video".equalsIgnoreCase(type);
	}

	public boolean isDocumento() {
		return "document".equalsIgnoreCase(type);
	}

	public boolean isMidia() {
		return isImagem() || isAudio() || isVideo() || isDocumento();
	}

	// nome do Wati pra mídia vem no campo "data", ex: "data/images/<uuid>.jpg" -
	// usado tanto pra exibir o nome do documento quanto pra montar a URL do proxy de mídia
	public String getNomeArquivo() {
		if (data == null) {
			return "";
		}
		int barra = data.lastIndexOf('/');
		return barra >= 0 ? data.substring(barra + 1) : data;
	}

	public String getDataFormatada() {
		try {
			long ts = Long.parseLong(getTimestamp());
			if (ts > 0) {
				SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yy HH:mm", new Locale("pt", "BR"));
				sdf.setTimeZone(TimeZone.getTimeZone("America/Sao_Paulo"));
				return sdf.format(new Date(ts * 1000L));
			}
		} catch (NumberFormatException e) {
			// timestamp ausente (ex: mensagem de template) - cai pro "created"
		}
		if (created != null && created.length() >= 16) {
			// "created" vem em ISO UTC, ex: 2026-12-08T15:49:25.812Z - so corta sem reparsear fuso
			return created.substring(8, 10) + "/" + created.substring(5, 7) + "/" + created.substring(2, 4)
					+ " " + created.substring(11, 16);
		}
		return "";
	}
}
