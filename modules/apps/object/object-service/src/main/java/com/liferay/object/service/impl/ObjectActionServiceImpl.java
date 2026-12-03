/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.service.impl;

import com.liferay.object.constants.ObjectActionExecutorConstants;
import com.liferay.object.constants.ObjectActionKeys;
import com.liferay.object.definition.security.permission.resource.ObjectDefinitionPortletResourcePermissionRegistryUtil;
import com.liferay.object.model.ObjectAction;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.service.base.ObjectActionServiceBaseImpl;
import com.liferay.object.service.persistence.ObjectDefinitionPersistence;
import com.liferay.petra.string.CharPool;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.aop.AopService;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermission;
import com.liferay.portal.kernel.security.permission.resource.PortletResourcePermission;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.UnicodeProperties;
import com.liferay.portal.kernel.util.Validator;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Marco Leo
 */
@Component(
	property = {
		"json.web.service.context.name=object",
		"json.web.service.context.path=ObjectAction"
	},
	service = AopService.class
)
public class ObjectActionServiceImpl extends ObjectActionServiceBaseImpl {

	@Override
	public ObjectAction addObjectAction(
			String externalReferenceCode, long objectDefinitionId,
			boolean active, String conditionExpression,
			Map<Locale, String> descriptionMap,
			Map<Locale, String> errorMessageMap, Map<Locale, String> labelMap,
			String name, String objectActionExecutorKey,
			String objectActionTriggerKey,
			UnicodeProperties parametersUnicodeProperties, boolean system)
		throws PortalException {

		_objectDefinitionModelResourcePermission.check(
			getPermissionChecker(), objectDefinitionId, ActionKeys.UPDATE);

		_validateParametersUnicodeProperties(
			objectActionExecutorKey, StringPool.BLANK, new UnicodeProperties(),
			parametersUnicodeProperties);

		return objectActionLocalService.addObjectAction(
			externalReferenceCode, getUserId(), objectDefinitionId, active,
			conditionExpression, descriptionMap, errorMessageMap, labelMap,
			name, objectActionExecutorKey, objectActionTriggerKey,
			parametersUnicodeProperties, system);
	}

	@Override
	public ObjectAction deleteObjectAction(long objectActionId)
		throws PortalException {

		ObjectAction objectAction = objectActionPersistence.findByPrimaryKey(
			objectActionId);

		_objectDefinitionModelResourcePermission.check(
			getPermissionChecker(), objectAction.getObjectDefinitionId(),
			ActionKeys.UPDATE);

		return objectActionLocalService.deleteObjectAction(objectAction);
	}

	@Override
	public ObjectAction getObjectAction(long objectActionId)
		throws PortalException {

		ObjectAction objectAction = objectActionPersistence.findByPrimaryKey(
			objectActionId);

		_objectDefinitionModelResourcePermission.check(
			getPermissionChecker(), objectAction.getObjectDefinitionId(),
			ActionKeys.VIEW);

		return objectActionPersistence.findByPrimaryKey(objectActionId);
	}

	@Override
	public ObjectAction updateObjectAction(
			String externalReferenceCode, long objectActionId, boolean active,
			String conditionExpression, Map<Locale, String> descriptionMap,
			Map<Locale, String> errorMessageMap, Map<Locale, String> labelMap,
			String name, String objectActionExecutorKey,
			String objectActionTriggerKey,
			UnicodeProperties parametersUnicodeProperties)
		throws PortalException {

		ObjectAction objectAction = objectActionPersistence.findByPrimaryKey(
			objectActionId);

		_objectDefinitionModelResourcePermission.check(
			getPermissionChecker(), objectAction.getObjectDefinitionId(),
			ActionKeys.UPDATE);

		_validateParametersUnicodeProperties(
			objectActionExecutorKey, objectAction.getObjectActionExecutorKey(),
			objectAction.getParametersUnicodeProperties(),
			parametersUnicodeProperties);

		return objectActionLocalService.updateObjectAction(
			externalReferenceCode, objectActionId, active, conditionExpression,
			descriptionMap, errorMessageMap, labelMap, name,
			objectActionExecutorKey, objectActionTriggerKey,
			parametersUnicodeProperties);
	}

	private void _validateParametersUnicodeProperties(
			String objectActionExecutorKey, String oldObjectActionExecutorKey,
			UnicodeProperties oldParametersUnicodeProperties,
			UnicodeProperties parametersUnicodeProperties)
		throws PortalException {

		if (!parametersUnicodeProperties.containsKey("urlHostsAllowed")) {
			parametersUnicodeProperties.put(
				"urlHostsAllowed",
				oldParametersUnicodeProperties.get("urlHostsAllowed"));
		}

		if (!parametersUnicodeProperties.containsKey(
				"urlLocalNetworkAccessEnabled")) {

			parametersUnicodeProperties.put(
				"urlLocalNetworkAccessEnabled",
				oldParametersUnicodeProperties.get(
					"urlLocalNetworkAccessEnabled"));
		}

		PermissionChecker permissionChecker = getPermissionChecker();

		if (permissionChecker.isCompanyAdmin()) {
			return;
		}

		if (Objects.equals(
				objectActionExecutorKey,
				ObjectActionExecutorConstants.KEY_ADD_OBJECT_ENTRY)) {

			String objectDefinitionExternalReferenceCode = GetterUtil.getString(
				parametersUnicodeProperties.get(
					"objectDefinitionExternalReferenceCode"));

			ObjectDefinition objectDefinition = null;

			if (Validator.isNotNull(objectDefinitionExternalReferenceCode)) {
				objectDefinition = _objectDefinitionPersistence.fetchByERC_C(
					objectDefinitionExternalReferenceCode,
					permissionChecker.getCompanyId());
			}
			else {
				objectDefinition =
					_objectDefinitionPersistence.fetchByPrimaryKey(
						GetterUtil.getLong(
							parametersUnicodeProperties.get(
								"objectDefinitionId")));
			}

			if ((objectDefinition == null) ||
				(Objects.equals(
					objectActionExecutorKey, oldObjectActionExecutorKey) &&
				 (objectDefinition.getObjectDefinitionId() ==
					 GetterUtil.getLong(
						 oldParametersUnicodeProperties.get(
							 "objectDefinitionId"))))) {

				return;
			}

			if (objectDefinition.isUnmodifiableSystemObject()) {
				throw new PrincipalException.MustBeCompanyAdmin(
					permissionChecker);
			}

			PortletResourcePermission portletResourcePermission =
				ObjectDefinitionPortletResourcePermissionRegistryUtil.
					getService(objectDefinition.getResourceName());

			if (portletResourcePermission == null) {
				_objectDefinitionModelResourcePermission.check(
					permissionChecker, objectDefinition, ActionKeys.UPDATE);

				return;
			}

			portletResourcePermission.check(
				permissionChecker, 0, ObjectActionKeys.ADD_OBJECT_ENTRY);

			if (objectDefinition.isAccountEntryRestricted() &&
				!permissionChecker.hasPermission(
					0, objectDefinition.getResourceName(), 0,
					ObjectActionKeys.ADD_OBJECT_ENTRY)) {

				throw new PrincipalException.MustHavePermission(
					permissionChecker, objectDefinition.getResourceName(), 0,
					ObjectActionKeys.ADD_OBJECT_ENTRY);
			}

			return;
		}

		if (!Objects.equals(
				objectActionExecutorKey,
				ObjectActionExecutorConstants.KEY_WEBHOOK)) {

			return;
		}

		String oldURLHostsAllowed = StringUtil.removeChar(
			GetterUtil.getString(
				oldParametersUnicodeProperties.get("urlHostsAllowed")),
			CharPool.SPACE);
		boolean oldURLLocalNetworkAccessEnabled = GetterUtil.getBoolean(
			oldParametersUnicodeProperties.get("urlLocalNetworkAccessEnabled"));
		String urlHostsAllowed = StringUtil.removeChar(
			GetterUtil.getString(
				parametersUnicodeProperties.get("urlHostsAllowed")),
			CharPool.SPACE);
		boolean urlLocalNetworkAccessEnabled = GetterUtil.getBoolean(
			parametersUnicodeProperties.get("urlLocalNetworkAccessEnabled"));

		if (!Objects.equals(oldURLHostsAllowed, urlHostsAllowed) ||
			(oldURLLocalNetworkAccessEnabled != urlLocalNetworkAccessEnabled)) {

			throw new PrincipalException.MustBeCompanyAdmin(permissionChecker);
		}

		if (oldURLLocalNetworkAccessEnabled &&
			!Objects.equals(
				oldParametersUnicodeProperties.get("url"),
				parametersUnicodeProperties.get("url"))) {

			throw new PrincipalException.MustBeCompanyAdmin(permissionChecker);
		}
	}

	@Reference(
		target = "(model.class.name=com.liferay.object.model.ObjectDefinition)"
	)
	private ModelResourcePermission<ObjectDefinition>
		_objectDefinitionModelResourcePermission;

	@Reference
	private ObjectDefinitionPersistence _objectDefinitionPersistence;

}