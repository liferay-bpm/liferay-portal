/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.service.test;

import com.liferay.account.constants.AccountConstants;
import com.liferay.account.model.AccountEntry;
import com.liferay.account.model.AccountRole;
import com.liferay.account.service.AccountEntryLocalService;
import com.liferay.account.service.AccountEntryUserRelLocalService;
import com.liferay.account.service.AccountRoleLocalService;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.object.constants.ObjectActionExecutorConstants;
import com.liferay.object.constants.ObjectActionKeys;
import com.liferay.object.constants.ObjectActionTriggerConstants;
import com.liferay.object.model.ObjectAction;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.service.ObjectActionLocalService;
import com.liferay.object.service.ObjectActionService;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectRelationshipLocalService;
import com.liferay.object.test.util.ObjectDefinitionTestUtil;
import com.liferay.object.test.util.ObjectRelationshipTestUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.RoleConstants;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.auth.PrincipalThreadLocal;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.AssertUtils;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.UnicodeProperties;
import com.liferay.portal.kernel.util.UnicodePropertiesBuilder;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.security.script.management.test.util.ScriptManagementConfigurationTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.vulcan.util.LocalizedMapUtil;

import java.io.Closeable;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Brian Wing Shun Chan
 */
@RunWith(Arquillian.class)
public class ObjectActionServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_guestUser = _userLocalService.getGuestUser(
			TestPropsValues.getCompanyId());
		_objectDefinition =
			ObjectDefinitionTestUtil.addCustomObjectDefinition();
		_originalName = PrincipalThreadLocal.getName();
		_originalPermissionChecker =
			PermissionThreadLocal.getPermissionChecker();
		_user = TestPropsValues.getUser();
	}

	@After
	public void tearDown() {
		PermissionThreadLocal.setPermissionChecker(_originalPermissionChecker);

		PrincipalThreadLocal.setName(_originalName);
	}

	@Test
	public void testAddObjectAction() throws Exception {

		// Object action permissions

		try {
			_testAddObjectAction(_guestUser);

			Assert.fail();
		}
		catch (PrincipalException.MustHavePermission principalException) {
			String message = principalException.getMessage();

			Assert.assertTrue(
				message.contains(
					"User " + _guestUser.getUserId() +
						" must have UPDATE permission for"));
		}

		_testAddObjectAction(_user);

		// Object entry target permissions

		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		_resourcePermissionLocalService.setResourcePermissions(
			TestPropsValues.getCompanyId(), ObjectDefinition.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(_objectDefinition.getObjectDefinitionId()),
			role.getRoleId(), new String[] {ActionKeys.UPDATE});

		User user = _addUser(role);

		_setUser(user);

		AssertUtils.assertFailure(
			PrincipalException.MustBeCompanyAdmin.class,
			StringBundler.concat(
				"User ", user.getUserId(), " must be the company ",
				"administrator to perform the action"),
			() -> _addObjectEntryObjectAction(
				_objectDefinitionLocalService.fetchSystemObjectDefinition(
					TestPropsValues.getCompanyId(), "User")));

		ObjectDefinition draftObjectDefinition =
			ObjectDefinitionTestUtil.addCustomObjectDefinition();

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", user.getUserId(), " must have UPDATE permission for ",
				ObjectDefinition.class.getName(), StringPool.SPACE,
				draftObjectDefinition.getObjectDefinitionId()),
			() -> _addObjectEntryObjectAction(draftObjectDefinition));

		_resourcePermissionLocalService.setResourcePermissions(
			TestPropsValues.getCompanyId(), ObjectDefinition.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(draftObjectDefinition.getObjectDefinitionId()),
			role.getRoleId(), new String[] {ActionKeys.UPDATE});

		_setUser(user);

		_objectActionLocalService.deleteObjectAction(
			_addObjectEntryObjectAction(draftObjectDefinition));

		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition();

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", user.getUserId(),
				" must have ADD_OBJECT_ENTRY permission for ",
				objectDefinition.getResourceName(), StringPool.SPACE),
			() -> _addObjectEntryObjectAction(objectDefinition));

		RoleTestUtil.addResourcePermission(
			role, objectDefinition.getResourceName(),
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()),
			ObjectActionKeys.ADD_OBJECT_ENTRY);

		_setUser(user);

		_objectActionLocalService.deleteObjectAction(
			_addObjectEntryObjectAction(objectDefinition));

		AccountEntry accountEntry = _accountEntryLocalService.addAccountEntry(
			StringPool.BLANK, TestPropsValues.getUserId(),
			AccountConstants.PARENT_ACCOUNT_ENTRY_ID_DEFAULT,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(), null,
			null, null, RandomTestUtil.randomString(),
			AccountConstants.ACCOUNT_ENTRY_TYPE_BUSINESS,
			WorkflowConstants.STATUS_APPROVED,
			ServiceContextTestUtil.getServiceContext());

		_accountEntryUserRelLocalService.addAccountEntryUserRel(
			accountEntry.getAccountEntryId(), user.getUserId());

		ObjectDefinition accountEntryRestrictedObjectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition();

		_objectDefinitionLocalService.enableAccountEntryRestricted(
			ObjectRelationshipTestUtil.addObjectRelationship(
				_objectRelationshipLocalService,
				_objectDefinitionLocalService.fetchSystemObjectDefinition(
					TestPropsValues.getCompanyId(), "AccountEntry"),
				accountEntryRestrictedObjectDefinition));

		AccountRole accountRole = _accountRoleLocalService.addAccountRole(
			RandomTestUtil.randomString(), TestPropsValues.getUserId(),
			accountEntry.getAccountEntryId(), RandomTestUtil.randomString(),
			null, null);

		RoleTestUtil.addResourcePermission(
			accountRole.getRole(),
			accountEntryRestrictedObjectDefinition.getResourceName(),
			ResourceConstants.SCOPE_GROUP_TEMPLATE, "0",
			ObjectActionKeys.ADD_OBJECT_ENTRY);

		_accountRoleLocalService.associateUser(
			accountEntry.getAccountEntryId(), accountRole.getAccountRoleId(),
			user.getUserId());

		_setUser(user);

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", user.getUserId(),
				" must have ADD_OBJECT_ENTRY permission for ",
				accountEntryRestrictedObjectDefinition.getResourceName(),
				StringPool.SPACE),
			() -> _addObjectEntryObjectAction(
				accountEntryRestrictedObjectDefinition));

		RoleTestUtil.addResourcePermission(
			role, accountEntryRestrictedObjectDefinition.getResourceName(),
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()),
			ObjectActionKeys.ADD_OBJECT_ENTRY);

		_setUser(user);

		_objectActionLocalService.deleteObjectAction(
			_addObjectEntryObjectAction(
				accountEntryRestrictedObjectDefinition));

		// Webhook local network access permissions

		AssertUtils.assertFailure(
			PrincipalException.MustBeCompanyAdmin.class,
			StringBundler.concat(
				"User ", user.getUserId(), " must be the company ",
				"administrator to perform the action"),
			() -> _addWebhookObjectAction(
				UnicodePropertiesBuilder.put(
					"url", "https://standalone.com"
				).put(
					"urlHostsAllowed", "standalone.com"
				).build()));

		AssertUtils.assertFailure(
			PrincipalException.MustBeCompanyAdmin.class,
			StringBundler.concat(
				"User ", user.getUserId(), " must be the company ",
				"administrator to perform the action"),
			() -> _addWebhookObjectAction(
				UnicodePropertiesBuilder.put(
					"url", "https://standalone.com"
				).put(
					"urlLocalNetworkAccessEnabled", "true"
				).build()));

		_objectActionLocalService.deleteObjectAction(
			_addWebhookObjectAction(
				UnicodePropertiesBuilder.put(
					"url", "https://standalone.com"
				).put(
					"urlHostsAllowed", StringPool.BLANK
				).put(
					"urlLocalNetworkAccessEnabled", "false"
				).build()));

		_setUser(_user);

		ObjectAction objectAction = _addWebhookObjectAction(
			UnicodePropertiesBuilder.put(
				"url", "https://standalone.com"
			).put(
				"urlHostsAllowed", "standalone.com"
			).put(
				"urlLocalNetworkAccessEnabled", "true"
			).build());

		UnicodeProperties parametersUnicodeProperties =
			objectAction.getParametersUnicodeProperties();

		Assert.assertEquals(
			"standalone.com",
			parametersUnicodeProperties.get("urlHostsAllowed"));
		Assert.assertEquals(
			"true",
			parametersUnicodeProperties.get("urlLocalNetworkAccessEnabled"));

		_objectActionLocalService.deleteObjectAction(objectAction);

		_accountEntryLocalService.deleteAccountEntry(accountEntry);

		_objectDefinitionLocalService.deleteObjectDefinition(
			accountEntryRestrictedObjectDefinition);
		_objectDefinitionLocalService.deleteObjectDefinition(
			draftObjectDefinition);
		_objectDefinitionLocalService.deleteObjectDefinition(objectDefinition);

		_userLocalService.deleteUser(user);

		_roleLocalService.deleteRole(role);
	}

	@Test
	public void testDeleteObjectAction() throws Exception {
		try {
			_testDeleteObjectAction(_guestUser);

			Assert.fail();
		}
		catch (PrincipalException.MustHavePermission principalException) {
			String message = principalException.getMessage();

			Assert.assertTrue(
				message.contains(
					"User " + _guestUser.getUserId() +
						" must have UPDATE permission for"));
		}

		_testDeleteObjectAction(_user);
	}

	@Test
	public void testGetObjectAction() throws Exception {
		try {
			_testGetObjectAction(_guestUser);
		}
		catch (PrincipalException.MustHavePermission principalException) {
			String message = principalException.getMessage();

			Assert.assertTrue(
				message.contains(
					"User " + _guestUser.getUserId() +
						" must have VIEW permission for"));
		}

		_testGetObjectAction(_user);
	}

	@Test
	public void testUpdateObjectAction() throws Exception {

		// Object action permissions

		try {
			_testUpdateObjectAction(_guestUser);

			Assert.fail();
		}
		catch (PrincipalException.MustHavePermission principalException) {
			String message = principalException.getMessage();

			Assert.assertTrue(
				message.contains(
					"User " + _guestUser.getUserId() +
						" must have UPDATE permission for"));
		}

		_testUpdateObjectAction(_user);

		// Omit network access parameters as an admin user

		ObjectAction objectAction1 = _objectActionLocalService.addObjectAction(
			RandomTestUtil.randomString(), TestPropsValues.getUserId(),
			_objectDefinition.getObjectDefinitionId(), true, StringPool.BLANK,
			LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
			LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
			LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
			RandomTestUtil.randomString(),
			ObjectActionExecutorConstants.KEY_WEBHOOK,
			ObjectActionTriggerConstants.KEY_ON_AFTER_ADD,
			UnicodePropertiesBuilder.put(
				"url", "https://standalone.com"
			).put(
				"urlHostsAllowed", "standalone.com"
			).put(
				"urlLocalNetworkAccessEnabled", "true"
			).build(),
			false);

		ObjectAction objectAction2 = _updateObjectAction(
			objectAction1, ObjectActionExecutorConstants.KEY_WEBHOOK,
			UnicodePropertiesBuilder.put(
				"url", "https://onafteradd.com"
			).build());

		UnicodeProperties parametersUnicodeProperties =
			objectAction2.getParametersUnicodeProperties();

		Assert.assertEquals(
			"standalone.com",
			parametersUnicodeProperties.get("urlHostsAllowed"));
		Assert.assertEquals(
			"true",
			parametersUnicodeProperties.get("urlLocalNetworkAccessEnabled"));

		_objectActionLocalService.deleteObjectAction(objectAction2);

		// Update network access parameters as a regular user

		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		RoleTestUtil.addResourcePermission(
			role, ObjectDefinition.class.getName(),
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()), ActionKeys.UPDATE);

		User user = _addUser(role);

		_setUser(user);

		ObjectAction objectAction3 = _objectActionLocalService.addObjectAction(
			RandomTestUtil.randomString(), TestPropsValues.getUserId(),
			_objectDefinition.getObjectDefinitionId(), true, StringPool.BLANK,
			LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
			LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
			LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
			RandomTestUtil.randomString(),
			ObjectActionExecutorConstants.KEY_WEBHOOK,
			ObjectActionTriggerConstants.KEY_ON_AFTER_ADD,
			UnicodePropertiesBuilder.put(
				"url", "https://standalone.com"
			).put(
				"urlHostsAllowed", "standalone.com"
			).put(
				"urlLocalNetworkAccessEnabled", "true"
			).build(),
			false);

		AssertUtils.assertFailure(
			PrincipalException.MustBeCompanyAdmin.class,
			StringBundler.concat(
				"User ", user.getUserId(), " must be the company ",
				"administrator to perform the action"),
			() -> _updateObjectAction(
				objectAction3, ObjectActionExecutorConstants.KEY_WEBHOOK,
				UnicodePropertiesBuilder.put(
					"url", "https://standalone.com"
				).put(
					"urlHostsAllowed", "onafteradd.com"
				).build()));

		AssertUtils.assertFailure(
			PrincipalException.MustBeCompanyAdmin.class,
			StringBundler.concat(
				"User ", user.getUserId(), " must be the company ",
				"administrator to perform the action"),
			() -> _updateObjectAction(
				objectAction3, ObjectActionExecutorConstants.KEY_WEBHOOK,
				UnicodePropertiesBuilder.put(
					"url", "https://standalone.com"
				).put(
					"urlLocalNetworkAccessEnabled", "false"
				).build()));

		// Update only the URL with local network access as a regular user

		AssertUtils.assertFailure(
			PrincipalException.MustBeCompanyAdmin.class,
			StringBundler.concat(
				"User ", user.getUserId(), " must be the company ",
				"administrator to perform the action"),
			() -> _updateObjectAction(
				objectAction3, ObjectActionExecutorConstants.KEY_WEBHOOK,
				UnicodePropertiesBuilder.put(
					"url", "https://onafteradd.com"
				).build()));

		// Update other fields as a regular user

		ObjectAction objectAction4 = _updateObjectAction(
			objectAction3, ObjectActionExecutorConstants.KEY_WEBHOOK,
			UnicodePropertiesBuilder.put(
				"secret", RandomTestUtil.randomString()
			).put(
				"url", "https://standalone.com"
			).build());

		parametersUnicodeProperties =
			objectAction4.getParametersUnicodeProperties();

		Assert.assertEquals(
			"standalone.com",
			parametersUnicodeProperties.get("urlHostsAllowed"));
		Assert.assertEquals(
			"true",
			parametersUnicodeProperties.get("urlLocalNetworkAccessEnabled"));

		// Update the action executor as a regular user

		try (Closeable closeable =
				ScriptManagementConfigurationTestUtil.saveWithCloseable(true)) {

			ObjectAction objectAction5 = _updateObjectAction(
				objectAction4, ObjectActionExecutorConstants.KEY_GROOVY,
				UnicodePropertiesBuilder.put(
					"script", "println 'onAfterAdd'"
				).build());

			parametersUnicodeProperties =
				objectAction5.getParametersUnicodeProperties();

			Assert.assertFalse(
				parametersUnicodeProperties.containsKey("urlHostsAllowed"));
			Assert.assertFalse(
				parametersUnicodeProperties.containsKey(
					"urlLocalNetworkAccessEnabled"));

			ObjectDefinition userObjectDefinition =
				_objectDefinitionLocalService.fetchSystemObjectDefinition(
					TestPropsValues.getCompanyId(), "User");

			AssertUtils.assertFailure(
				PrincipalException.MustBeCompanyAdmin.class,
				StringBundler.concat(
					"User ", user.getUserId(), " must be the company ",
					"administrator to perform the action"),
				() -> _updateObjectAction(
					objectAction5,
					ObjectActionExecutorConstants.KEY_ADD_OBJECT_ENTRY,
					UnicodePropertiesBuilder.put(
						"objectDefinitionExternalReferenceCode",
						userObjectDefinition.getExternalReferenceCode()
					).put(
						"predefinedValues", _getPredefinedValuesJSON()
					).build()));

			_objectActionLocalService.deleteObjectAction(objectAction5);
		}

		// Update the webhook URL without local network access as a regular user

		ObjectAction objectAction6 = _objectActionLocalService.addObjectAction(
			RandomTestUtil.randomString(), TestPropsValues.getUserId(),
			_objectDefinition.getObjectDefinitionId(), true, StringPool.BLANK,
			LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
			LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
			LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
			RandomTestUtil.randomString(),
			ObjectActionExecutorConstants.KEY_WEBHOOK,
			ObjectActionTriggerConstants.KEY_ON_AFTER_ADD,
			UnicodePropertiesBuilder.put(
				"url", "https://standalone.com"
			).build(),
			false);

		ObjectAction objectAction7 = _updateObjectAction(
			objectAction6, ObjectActionExecutorConstants.KEY_WEBHOOK,
			UnicodePropertiesBuilder.put(
				"url", "https://onafteradd.com"
			).build());

		parametersUnicodeProperties =
			objectAction7.getParametersUnicodeProperties();

		Assert.assertEquals(
			"https://onafteradd.com", parametersUnicodeProperties.get("url"));

		_objectActionLocalService.deleteObjectAction(objectAction7);

		// Update without changing the object entry target as a regular user

		String predefinedValuesJSON = _getPredefinedValuesJSON();
		ObjectDefinition userObjectDefinition =
			_objectDefinitionLocalService.fetchSystemObjectDefinition(
				TestPropsValues.getCompanyId(), "User");

		ObjectAction objectAction8 = _objectActionLocalService.addObjectAction(
			RandomTestUtil.randomString(), TestPropsValues.getUserId(),
			_objectDefinition.getObjectDefinitionId(), true, StringPool.BLANK,
			LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
			LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
			LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
			RandomTestUtil.randomString(),
			ObjectActionExecutorConstants.KEY_ADD_OBJECT_ENTRY,
			ObjectActionTriggerConstants.KEY_ON_AFTER_ADD,
			UnicodePropertiesBuilder.put(
				"objectDefinitionId",
				String.valueOf(userObjectDefinition.getObjectDefinitionId())
			).put(
				"predefinedValues", predefinedValuesJSON
			).build(),
			false);

		ObjectAction objectAction9 = _updateObjectAction(
			objectAction8, ObjectActionExecutorConstants.KEY_ADD_OBJECT_ENTRY,
			UnicodePropertiesBuilder.put(
				"objectDefinitionExternalReferenceCode",
				userObjectDefinition.getExternalReferenceCode()
			).put(
				"objectDefinitionId",
				String.valueOf(userObjectDefinition.getObjectDefinitionId())
			).put(
				"predefinedValues", predefinedValuesJSON
			).build());

		parametersUnicodeProperties =
			objectAction9.getParametersUnicodeProperties();

		Assert.assertEquals(
			String.valueOf(userObjectDefinition.getObjectDefinitionId()),
			parametersUnicodeProperties.get("objectDefinitionId"));

		// Update only the action executor as a regular user

		ObjectAction objectAction10 = _updateObjectAction(
			objectAction9,
			ObjectActionExecutorConstants.KEY_UPDATE_OBJECT_ENTRY,
			UnicodePropertiesBuilder.put(
				"objectDefinitionId",
				String.valueOf(userObjectDefinition.getObjectDefinitionId())
			).put(
				"predefinedValues", predefinedValuesJSON
			).build());

		AssertUtils.assertFailure(
			PrincipalException.MustBeCompanyAdmin.class,
			StringBundler.concat(
				"User ", user.getUserId(), " must be the company ",
				"administrator to perform the action"),
			() -> _updateObjectAction(
				objectAction10,
				ObjectActionExecutorConstants.KEY_ADD_OBJECT_ENTRY,
				UnicodePropertiesBuilder.put(
					"objectDefinitionId",
					String.valueOf(userObjectDefinition.getObjectDefinitionId())
				).put(
					"predefinedValues", predefinedValuesJSON
				).build()));

		// Update the object entry target as a regular user

		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition();

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", user.getUserId(),
				" must have ADD_OBJECT_ENTRY permission for ",
				objectDefinition.getResourceName(), StringPool.SPACE),
			() -> _updateObjectAction(
				objectAction10,
				ObjectActionExecutorConstants.KEY_ADD_OBJECT_ENTRY,
				UnicodePropertiesBuilder.put(
					"objectDefinitionId",
					String.valueOf(objectDefinition.getObjectDefinitionId())
				).put(
					"predefinedValues", "[]"
				).build()));

		RoleTestUtil.addResourcePermission(
			role, objectDefinition.getResourceName(),
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()),
			ObjectActionKeys.ADD_OBJECT_ENTRY);

		_setUser(user);

		ObjectAction objectAction11 = _updateObjectAction(
			objectAction10, ObjectActionExecutorConstants.KEY_ADD_OBJECT_ENTRY,
			UnicodePropertiesBuilder.put(
				"objectDefinitionId",
				String.valueOf(objectDefinition.getObjectDefinitionId())
			).put(
				"predefinedValues", "[]"
			).build());

		AssertUtils.assertFailure(
			PrincipalException.MustBeCompanyAdmin.class,
			StringBundler.concat(
				"User ", user.getUserId(), " must be the company ",
				"administrator to perform the action"),
			() -> _updateObjectAction(
				objectAction11,
				ObjectActionExecutorConstants.KEY_ADD_OBJECT_ENTRY,
				UnicodePropertiesBuilder.put(
					"objectDefinitionId",
					String.valueOf(userObjectDefinition.getObjectDefinitionId())
				).put(
					"predefinedValues", predefinedValuesJSON
				).build()));

		_objectActionLocalService.deleteObjectAction(objectAction11);

		_objectDefinitionLocalService.deleteObjectDefinition(objectDefinition);

		_userLocalService.deleteUser(user);

		_roleLocalService.deleteRole(role);
	}

	private ObjectAction _addObjectAction(User user) throws Exception {
		return _objectActionLocalService.addObjectAction(
			RandomTestUtil.randomString(), user.getUserId(),
			_objectDefinition.getObjectDefinitionId(), true, StringPool.BLANK,
			LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
			LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
			LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
			RandomTestUtil.randomString(),
			ObjectActionExecutorConstants.KEY_WEBHOOK,
			ObjectActionTriggerConstants.KEY_ON_AFTER_ADD,
			UnicodePropertiesBuilder.put(
				"url", RandomTestUtil.randomString()
			).build(),
			false);
	}

	private ObjectAction _addObjectEntryObjectAction(
			ObjectDefinition objectDefinition)
		throws Exception {

		return _objectActionService.addObjectAction(
			RandomTestUtil.randomString(),
			_objectDefinition.getObjectDefinitionId(), true, StringPool.BLANK,
			LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
			LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
			LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
			RandomTestUtil.randomString(),
			ObjectActionExecutorConstants.KEY_ADD_OBJECT_ENTRY,
			ObjectActionTriggerConstants.KEY_ON_AFTER_ADD,
			UnicodePropertiesBuilder.put(
				"objectDefinitionId",
				String.valueOf(objectDefinition.getObjectDefinitionId())
			).put(
				"predefinedValues", _getPredefinedValuesJSON()
			).build(),
			false);
	}

	private User _addUser(Role role) throws Exception {
		User user = UserTestUtil.addUser();

		_userLocalService.addRoleUser(role.getRoleId(), user);

		return user;
	}

	private ObjectAction _addWebhookObjectAction(
			UnicodeProperties parametersUnicodeProperties)
		throws Exception {

		return _objectActionService.addObjectAction(
			RandomTestUtil.randomString(),
			_objectDefinition.getObjectDefinitionId(), true, StringPool.BLANK,
			LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
			LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
			LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
			RandomTestUtil.randomString(),
			ObjectActionExecutorConstants.KEY_WEBHOOK,
			ObjectActionTriggerConstants.KEY_ON_AFTER_ADD,
			parametersUnicodeProperties, false);
	}

	private JSONObject _getPredefinedValueJSONObject(String name) {
		return JSONUtil.put(
			"inputAsValue", true
		).put(
			"name", name
		).put(
			"value", RandomTestUtil.randomString()
		);
	}

	private String _getPredefinedValuesJSON() {
		return JSONUtil.putAll(
			_getPredefinedValueJSONObject("alternateName"),
			_getPredefinedValueJSONObject("emailAddress"),
			_getPredefinedValueJSONObject("familyName"),
			_getPredefinedValueJSONObject("givenName")
		).toString();
	}

	private void _setUser(User user) {
		PermissionThreadLocal.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(user));

		PrincipalThreadLocal.setName(user.getUserId());
	}

	private void _testAddObjectAction(User user) throws Exception {
		ObjectAction objectAction = null;

		try {
			_setUser(user);

			objectAction = _objectActionService.addObjectAction(
				RandomTestUtil.randomString(),
				_objectDefinition.getObjectDefinitionId(), true,
				StringPool.BLANK,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				RandomTestUtil.randomString(),
				ObjectActionExecutorConstants.KEY_WEBHOOK,
				ObjectActionTriggerConstants.KEY_ON_AFTER_ADD,
				UnicodePropertiesBuilder.put(
					"url", RandomTestUtil.randomString()
				).build(),
				false);
		}
		finally {
			if (objectAction != null) {
				_objectActionLocalService.deleteObjectAction(objectAction);
			}
		}
	}

	private void _testDeleteObjectAction(User user) throws Exception {
		ObjectAction deleteObjectAction = null;
		ObjectAction objectAction = null;

		try {
			_setUser(user);

			objectAction = _addObjectAction(user);

			deleteObjectAction = _objectActionService.deleteObjectAction(
				objectAction.getObjectActionId());
		}
		finally {
			if (deleteObjectAction == null) {
				_objectActionLocalService.deleteObjectAction(objectAction);
			}
		}
	}

	private void _testGetObjectAction(User user) throws Exception {
		ObjectAction objectAction = null;

		try {
			_setUser(user);

			objectAction = _addObjectAction(user);

			_objectActionService.getObjectAction(
				objectAction.getObjectActionId());
		}
		finally {
			if (objectAction != null) {
				_objectActionLocalService.deleteObjectAction(objectAction);
			}
		}
	}

	private void _testUpdateObjectAction(User user) throws Exception {
		ObjectAction objectAction = null;

		try {
			_setUser(user);

			objectAction = _addObjectAction(user);

			objectAction = _objectActionService.updateObjectAction(
				RandomTestUtil.randomString(), objectAction.getObjectActionId(),
				true, StringPool.BLANK,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				RandomTestUtil.randomString(),
				ObjectActionExecutorConstants.KEY_WEBHOOK,
				ObjectActionTriggerConstants.KEY_ON_AFTER_UPDATE,
				UnicodePropertiesBuilder.put(
					"secret", "standalone"
				).put(
					"url", "https://standalone.com"
				).build());
		}
		finally {
			if (objectAction != null) {
				_objectActionLocalService.deleteObjectAction(objectAction);
			}
		}
	}

	private ObjectAction _updateObjectAction(
			ObjectAction objectAction, String objectActionExecutorKey,
			UnicodeProperties parametersUnicodeProperties)
		throws Exception {

		return _objectActionService.updateObjectAction(
			objectAction.getExternalReferenceCode(),
			objectAction.getObjectActionId(), true, StringPool.BLANK,
			LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
			LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
			LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
			objectAction.getName(), objectActionExecutorKey,
			ObjectActionTriggerConstants.KEY_ON_AFTER_ADD,
			parametersUnicodeProperties);
	}

	@Inject
	private AccountEntryLocalService _accountEntryLocalService;

	@Inject
	private AccountEntryUserRelLocalService _accountEntryUserRelLocalService;

	@Inject
	private AccountRoleLocalService _accountRoleLocalService;

	private User _guestUser;

	@Inject
	private ObjectActionLocalService _objectActionLocalService;

	@Inject
	private ObjectActionService _objectActionService;

	@DeleteAfterTestRun
	private ObjectDefinition _objectDefinition;

	@Inject
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Inject
	private ObjectRelationshipLocalService _objectRelationshipLocalService;

	private String _originalName;
	private PermissionChecker _originalPermissionChecker;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Inject
	private RoleLocalService _roleLocalService;

	private User _user;

	@Inject(type = UserLocalService.class)
	private UserLocalService _userLocalService;

}