package com.raju.product.utility;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class ProductUtil {

	private static final String CHARSET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";

	public static String generateBarCodeNumber(long itemId) {
		// Pad itemId to 12 digits
		String base = String.format("%012d", itemId);

		// Calculate check digit
		int sum = 0;
		for (int i = 0; i < base.length(); i++) {
			int digit = Character.getNumericValue(base.charAt(i));
			sum += (i % 2 == 0) ? digit : digit * 3;
		}
		int checkDigit = (10 - (sum % 10)) % 10;

		return base + checkDigit; // 13-digit EAN code
	}

	public static String generateShopString(String input) {
		if (input == null) {
			input = "";
		}

		// Replace spaces with "-" and uppercase
		input = input.replace(" ", "-").toUpperCase();

		// Agar length >= 4 hai to sirf first 4 chars lo
		if (input.length() >= 4) {
			return input.substring(0, 4);
		}

		// Agar length < 4 hai to random chars append karo
		StringBuilder sb = new StringBuilder(input);
		Random random = new Random();

		while (sb.length() < 4) {
			int index = random.nextInt(CHARSET.length());
			sb.append(CHARSET.charAt(index));
		}

		return sb.toString();
	}

	public static Map<String, String> convertObjectArr2Map(List<Object[]> input) {

		Map<String, String> result = new HashMap<>();
		for (Object[] row : input) {
			String key = String.valueOf(row[0]);   // id or name
	        String value = String.valueOf(row[1]); // value

	        result.put(key, value);
		}
		return result;
	}

}
