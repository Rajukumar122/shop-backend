package com.raju.billing.dto;

import java.util.Map;

public class MainAuthResponse {

	@Override
	public String toString() {
		return "MainAuthResponse [data=" + data + ", metaData=" + metaData + "]";
	}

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
