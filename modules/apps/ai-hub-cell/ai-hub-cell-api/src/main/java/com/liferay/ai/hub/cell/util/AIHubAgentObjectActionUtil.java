/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.ai.hub.cell.util;

import com.liferay.ai.hub.cell.client.AIHubCellClient;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;

/**
 * @author Nícolas Moura
 */
public class AIHubAgentObjectActionUtil {

	public static boolean isEnabled(
		AIHubCellClient aiHubCellClient, long companyId) {

		if (FeatureFlagManagerUtil.isEnabled(companyId, "LPD-65215") &&
			AIHubAgentDefinitionServiceAccountUtil.isEnabled(
				aiHubCellClient, companyId)) {

			return true;
		}

		return false;
	}

}