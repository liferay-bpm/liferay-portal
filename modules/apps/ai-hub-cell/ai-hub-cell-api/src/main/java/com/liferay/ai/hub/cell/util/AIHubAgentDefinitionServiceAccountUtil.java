/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.ai.hub.cell.util;

import com.liferay.ai.hub.cell.client.AIHubCellClient;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.UserConstants;
import com.liferay.portal.kernel.service.UserLocalServiceUtil;

/**
 * @author Stefano Motta
 */
public class AIHubAgentDefinitionServiceAccountUtil {

	public static User fetchServiceAccountUser(
		String agentDefinitionExternalReferenceCode, long companyId) {

		try {
			User user = UserLocalServiceUtil.fetchUserByExternalReferenceCode(
				getExternalReferenceCode(agentDefinitionExternalReferenceCode),
				companyId);

			_validateServiceAccountUser(user);

			return user;
		}
		catch (PortalException portalException) {
			if (_log.isDebugEnabled()) {
				_log.debug(portalException);
			}

			return null;
		}
	}

	public static String getExternalReferenceCode(
		String agentDefinitionExternalReferenceCode) {

		return "AI_HUB_AGENT_DEFINITION_" +
			agentDefinitionExternalReferenceCode;
	}

	public static User getServiceAccountUser(
			String agentDefinitionExternalReferenceCode, long companyId)
		throws PortalException {

		User user = UserLocalServiceUtil.getUserByExternalReferenceCode(
			getExternalReferenceCode(agentDefinitionExternalReferenceCode),
			companyId);

		_validateServiceAccountUser(user);

		return user;
	}

	public static boolean isEnabled(
		AIHubCellClient aiHubCellClient, long companyId) {

		if (FeatureFlagManagerUtil.isEnabled(companyId, "LPD-62272") &&
			FeatureFlagManagerUtil.isEnabled(companyId, "LPD-108682") &&
			aiHubCellClient.isAIHubCellConfigured(companyId)) {

			return true;
		}

		return false;
	}

	private static void _validateServiceAccountUser(User user)
		throws PortalException {

		if (user == null) {
			return;
		}

		if (user.getType() != UserConstants.TYPE_SERVICE_ACCOUNT) {
			throw new PortalException(
				"User " + user.getUserId() + " is not a service account");
		}

		if (!user.isActive()) {
			throw new PortalException(
				"Service account " + user.getUserId() + " is inactive");
		}
	}

	private static final Log _log = LogFactoryUtil.getLog(
		AIHubAgentDefinitionServiceAccountUtil.class);

}