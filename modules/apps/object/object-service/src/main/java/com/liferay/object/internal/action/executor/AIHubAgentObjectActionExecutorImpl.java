/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.internal.action.executor;

import com.liferay.ai.hub.cell.client.AIHubCellClient;
import com.liferay.ai.hub.cell.util.AIHubAgentDefinitionServiceAccountUtil;
import com.liferay.dynamic.data.mapping.expression.DDMExpressionFactory;
import com.liferay.object.action.executor.BaseObjectActionExecutor;
import com.liferay.object.action.executor.ObjectActionExecutor;
import com.liferay.object.constants.ObjectActionConstants;
import com.liferay.object.constants.ObjectActionExecutorConstants;
import com.liferay.object.internal.action.util.ObjectActionStatusUtil;
import com.liferay.object.internal.action.util.ObjectEntryVariablesUtil;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.service.ObjectActionLocalService;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.system.SystemObjectDefinitionManagerRegistry;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.util.UnicodeProperties;
import com.liferay.portal.vulcan.dto.converter.DTOConverterRegistry;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Nícolas Moura
 */
@Component(service = ObjectActionExecutor.class)
public class AIHubAgentObjectActionExecutorImpl
	extends BaseObjectActionExecutor {

	@Override
	public String getKey() {
		return ObjectActionExecutorConstants.KEY_AI_HUB_AGENT;
	}

	@Override
	protected void doExecute(
			long companyId, long objectActionId,
			UnicodeProperties parametersUnicodeProperties,
			JSONObject payloadJSONObject, long userId)
		throws Exception {

		try {
			if (!FeatureFlagManagerUtil.isEnabled(companyId, "LPD-65215") ||
				!AIHubAgentDefinitionServiceAccountUtil.isEnabled(
					_aiHubCellClient, companyId)) {

				throw new PortalException(
					"The Run AI Hub Agent action is disabled for company " +
						companyId);
			}

			String agentExternalReferenceCode = parametersUnicodeProperties.get(
				"agentExternalReferenceCode");

			User serviceAccountUser =
				AIHubAgentDefinitionServiceAccountUtil.getServiceAccountUser(
					agentExternalReferenceCode, companyId);

			if (serviceAccountUser.getUserId() == userId) {
				return;
			}

			JSONObject aiHubAgentDefinitionJSONObject =
				_aiHubCellClient.getAIHubAgentDefinitionJSONObject(
					companyId, agentExternalReferenceCode,
					serviceAccountUser.getLanguageId());

			if (!aiHubAgentDefinitionJSONObject.getBoolean("active")) {
				throw new PortalException(
					"The AI Hub agent " + agentExternalReferenceCode +
						" is not active");
			}

			ObjectDefinition objectDefinition =
				_objectDefinitionLocalService.getObjectDefinition(
					payloadJSONObject.getLong("objectDefinitionId"));

			_aiHubCellClient.postAIHubAgentInstanceAsServiceAccount(
				true, companyId,
				_jsonFactory.createJSONObject(
					ObjectEntryVariablesUtil.getValues(
						_ddmExpressionFactory, objectDefinition,
						parametersUnicodeProperties,
						ObjectEntryVariablesUtil.getVariables(
							_dtoConverterRegistry, objectDefinition,
							payloadJSONObject,
							_systemObjectDefinitionManagerRegistry))),
				agentExternalReferenceCode, 10000);
		}
		catch (Exception exception) {

			// The write happens after the commit, so the rethrow below cannot
			// undo it

			ObjectActionStatusUtil.updateStatusAfterCommit(
				_objectActionLocalService, objectActionId,
				ObjectActionConstants.STATUS_FAILED);

			throw exception;
		}
	}

	@Reference
	private AIHubCellClient _aiHubCellClient;

	@Reference
	private DDMExpressionFactory _ddmExpressionFactory;

	@Reference
	private DTOConverterRegistry _dtoConverterRegistry;

	@Reference
	private JSONFactory _jsonFactory;

	@Reference
	private ObjectActionLocalService _objectActionLocalService;

	@Reference
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Reference
	private SystemObjectDefinitionManagerRegistry
		_systemObjectDefinitionManagerRegistry;

}