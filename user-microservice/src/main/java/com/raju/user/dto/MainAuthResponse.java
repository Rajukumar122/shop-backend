package com.raju.user.dto;

import java.util.Map;

public class MainAuthResponse {

	private Map<String, Object> data;
	
	private Map<String, Object> metaData;

	public Map<String, Object> getData() {
		return data;
	}

	public void setData(Map<String, Object> data) {
		this.data = data;
	}

	public Map<String, Object> getMetaData() {
		return metaData;
	}

	public void setMetaData(Map<String, Object> metaData) {
		this.metaData = metaData;
	}
	
	
}
