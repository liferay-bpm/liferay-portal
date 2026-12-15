/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.ai.hub.cell.util.test;

import com.liferay.ai.hub.cell.client.AIHubCellClient;
import com.liferay.ai.hub.cell.util.AIHubAgentObjectActionUtil;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.FeatureFlagTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.ProxyUtil;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.FeatureFlags;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Nícolas Moura
 */
@FeatureFlags(
	featureFlags = {
		@FeatureFlag("LPD-62272"), @FeatureFlag("LPD-65215"),
		@FeatureFlag("LPD-108682")
	}
)
@RunWith(Arquillian.class)
public class AIHubAgentObjectActionUtilTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testIsEnabled() throws Exception {
		try (SafeCloseable safeCloseable =
				FeatureFlagTestUtil.setFeatureFlagsWithSafeCloseable(
					false, "LPD-65215")) {

			Assert.assertFalse(
				AIHubAgentObjectActionUtil.isEnabled(
					_getAIHubCellClient(true), TestPropsValues.getCompanyId()));
		}

		Assert.assertFalse(
			AIHubAgentObjectActionUtil.isEnabled(
				_getAIHubCellClient(false), TestPropsValues.getCompanyId()));
		Assert.assertTrue(
			AIHubAgentObjectActionUtil.isEnabled(
				_getAIHubCellClient(true), TestPropsValues.getCompanyId()));
	}

	private AIHubCellClient _getAIHubCellClient(boolean configured) {
		return (AIHubCellClient)ProxyUtil.newProxyInstance(
			AIHubCellClient.class.getClassLoader(),
			new Class<?>[] {AIHubCellClient.class},
			(proxy, method, args) -> configured);
	}

}