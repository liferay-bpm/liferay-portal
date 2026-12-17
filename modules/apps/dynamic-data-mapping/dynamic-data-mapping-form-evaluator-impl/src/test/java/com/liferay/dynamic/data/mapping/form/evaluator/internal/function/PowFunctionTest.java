/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.dynamic.data.mapping.form.evaluator.internal.function;

import com.liferay.portal.kernel.test.AssertUtils;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.math.BigDecimal;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Selton Guedes
 */
public class PowFunctionTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testApply() {
		PowFunction powFunction = new PowFunction();

		Assert.assertEquals(
			new BigDecimal(81),
			powFunction.apply(new BigDecimal(3), new BigDecimal(4)));
		Assert.assertEquals(
			new BigDecimal(216),
			powFunction.apply(new BigDecimal(6), new BigDecimal(3)));

		BigDecimal bigDecimal = powFunction.apply(
			new BigDecimal(9999), new BigDecimal(2500));

		Assert.assertEquals(10000, bigDecimal.precision());

		AssertUtils.assertFailure(
			ArithmeticException.class, "Result may exceed 10000 digits",
			() -> powFunction.apply(
				new BigDecimal(9999), new BigDecimal(2501)));
	}

}