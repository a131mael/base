package br.com.aaf.base.whats.model;

import java.io.Serializable;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public class RetornoContatosWati implements Serializable {

	private static final long serialVersionUID = 1L;

	private String result;

	@JsonProperty("contact_list")
	private List<ContatoWati> contactList;

	public String getResult() {
		return result;
	}

	public void setResult(String result) {
		this.result = result;
	}

	public List<ContatoWati> getContactList() {
		return contactList;
	}

	public void setContactList(List<ContatoWati> contactList) {
		this.contactList = contactList;
	}
}
