package com.raju.billing.config;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Externalized shop identity, GST/tax, terminal, and invoice footer settings
 * loaded from application.properties (and overridable via environment variables).
 */
@Component
@ConfigurationProperties(prefix = "shop")
public class ShopProperties {

	private String name = "Cloth Management Shop";
	private String tagline = "Retail Apparel & Clothing Store";
	private String address = "Sarnarayan Saran, Bihar";
	private String stateName = "Bihar";
	private String stateCode = "10";
	private String phone = "+91-7091074951, +91-6299040295";
	private String email = "";
	private String website = "";
	private String gstin = "";
	private String pan = "";
	private String invoiceTitle = "RETAIL INVOICE";
	private BigDecimal gstRatePercent = BigDecimal.ZERO;
	private boolean taxInclusive = true;
	private String currencySymbol = "\u20B9";
	private String terminalId = "POS-01";
	private String terms = "Goods once sold can be exchanged within 7 days with original bill and intact tags.|Subject to local jurisdiction.";
	private String footerMessage = "Thank you for shopping with us! Visit Again.";

	public Map<String, Object> toMap() {
		Map<String, Object> map = new LinkedHashMap<>();
		map.put("name", name);
		map.put("tagline", tagline);
		map.put("address", address);
		map.put("stateName", stateName);
		map.put("stateCode", stateCode);
		map.put("phone", phone);
		map.put("email", email);
		map.put("website", website);
		map.put("gstin", gstin);
		map.put("pan", pan);
		map.put("invoiceTitle", invoiceTitle);
		map.put("gstRatePercent", gstRatePercent != null ? gstRatePercent : BigDecimal.ZERO);
		map.put("taxInclusive", taxInclusive);
		map.put("currencySymbol", currencySymbol);
		map.put("terminalId", terminalId);
		map.put("terms", terms);
		map.put("footerMessage", footerMessage);
		return map;
	}

	public String getName() { return name; }
	public void setName(String name) { this.name = name; }

	public String getTagline() { return tagline; }
	public void setTagline(String tagline) { this.tagline = tagline; }

	public String getAddress() { return address; }
	public void setAddress(String address) { this.address = address; }

	public String getStateName() { return stateName; }
	public void setStateName(String stateName) { this.stateName = stateName; }

	public String getStateCode() { return stateCode; }
	public void setStateCode(String stateCode) { this.stateCode = stateCode; }

	public String getPhone() { return phone; }
	public void setPhone(String phone) { this.phone = phone; }

	public String getEmail() { return email; }
	public void setEmail(String email) { this.email = email; }

	public String getWebsite() { return website; }
	public void setWebsite(String website) { this.website = website; }

	public String getGstin() { return gstin; }
	public void setGstin(String gstin) { this.gstin = gstin; }

	public String getPan() { return pan; }
	public void setPan(String pan) { this.pan = pan; }

	public String getInvoiceTitle() { return invoiceTitle; }
	public void setInvoiceTitle(String invoiceTitle) { this.invoiceTitle = invoiceTitle; }

	public BigDecimal getGstRatePercent() { return gstRatePercent; }
	public void setGstRatePercent(BigDecimal gstRatePercent) { this.gstRatePercent = gstRatePercent; }

	public boolean isTaxInclusive() { return taxInclusive; }
	public void setTaxInclusive(boolean taxInclusive) { this.taxInclusive = taxInclusive; }

	public String getCurrencySymbol() { return currencySymbol; }
	public void setCurrencySymbol(String currencySymbol) { this.currencySymbol = currencySymbol; }

	public String getTerminalId() { return terminalId; }
	public void setTerminalId(String terminalId) { this.terminalId = terminalId; }

	public String getTerms() { return terms; }
	public void setTerms(String terms) { this.terms = terms; }

	public String getFooterMessage() { return footerMessage; }
	public void setFooterMessage(String footerMessage) { this.footerMessage = footerMessage; }
}
