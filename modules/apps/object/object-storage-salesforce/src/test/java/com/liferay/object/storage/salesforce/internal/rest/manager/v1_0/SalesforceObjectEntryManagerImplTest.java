/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.storage.salesforce.internal.rest.manager.v1_0;

import com.liferay.account.model.AccountEntry;
import com.liferay.account.service.AccountEntryLocalService;
import com.liferay.object.constants.ObjectActionKeys;
import com.liferay.object.field.business.type.ObjectFieldBusinessType;
import com.liferay.object.field.business.type.ObjectFieldBusinessTypeRegistry;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectField;
import com.liferay.object.rest.dto.v1_0.ObjectEntry;
import com.liferay.object.rest.filter.factory.FilterFactory;
import com.liferay.object.rest.manager.http.ObjectEntryManagerHttp;
import com.liferay.object.scope.ObjectScopeProvider;
import com.liferay.object.scope.ObjectScopeProviderRegistry;
import com.liferay.object.service.ObjectFieldLocalService;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.json.JSONFactoryImpl;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.InlineSQLHelper;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactory;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermission;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermissionRegistryUtil;
import com.liferay.portal.kernel.security.permission.resource.PortletResourcePermission;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.HttpComponentsUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.portal.vulcan.dto.converter.DTOConverterContext;
import com.liferay.portal.vulcan.pagination.Pagination;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.function.ThrowingRunnable;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * @author Pedro Leite
 */
public class SalesforceObjectEntryManagerImplTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		_setUpAccountEntryLocalService();
		_setUpFilterFactory();
		_setUpInlineSQLHelper();
		_setUpModelResourcePermissionRegistryUtilMockedStatic();
		_setUpObjectEntryManagerHttp();
		_setUpObjectFieldLocalService();
		_setUpObjectScopeProviderRegistry();
		_setUpPermissionCheckerFactory();
	}

	@After
	public void tearDown() {
		_httpComponentsUtilMockedStatic.close();
		_modelResourcePermissionRegistryUtilMockedStatic.close();
	}

	@Test
	public void testAddObjectEntry() throws Exception {
		_setUpAccountEntryRestriction();

		_mockGet(_ACCOUNT_ENTRY_EXTERNAL_REFERENCE_CODE);

		JSONObject jsonObject = _jsonFactory.createJSONObject();

		jsonObject.put("id", RandomTestUtil.randomString());

		Mockito.when(
			_objectEntryManagerHttp.post(
				Mockito.anyLong(), Mockito.anyLong(), Mockito.anyString(),
				Mockito.any())
		).thenReturn(
			jsonObject
		);

		_assertMustHavePermission(
			ObjectActionKeys.ADD_OBJECT_ENTRY,
			() -> _addObjectEntry(RandomTestUtil.randomString()));

		Assert.assertNotNull(
			_addObjectEntry(_ACCOUNT_ENTRY_EXTERNAL_REFERENCE_CODE));

		Mockito.verify(
			_objectEntryManagerHttp
		).post(
			Mockito.anyLong(), Mockito.anyLong(), Mockito.anyString(),
			Mockito.any()
		);
	}

	@Test
	public void testDeleteObjectEntry() throws Exception {
		_setUpAccountEntryRestriction();

		_mockGet(RandomTestUtil.randomString());

		_assertMustHavePermission(ActionKeys.DELETE, this::_deleteObjectEntry);

		_mockGet(_ACCOUNT_ENTRY_EXTERNAL_REFERENCE_CODE);

		_deleteObjectEntry();

		Mockito.verify(
			_objectEntryManagerHttp
		).delete(
			Mockito.anyLong(), Mockito.anyLong(), Mockito.anyString()
		);
	}

	@Test
	public void testGetObjectEntries() throws Exception {
		_testGetObjectEntriesWithAccountEntryRestriction();
		_testGetObjectEntriesWithSearch("test\\\\", "test\\");
		_testGetObjectEntriesWithSearch("test\\}", "test}");
	}

	@Test
	public void testGetObjectEntry() throws Exception {
		_setUpAccountEntryRestriction();

		_mockGet(RandomTestUtil.randomString());

		_assertMustHavePermission(ActionKeys.VIEW, () -> _getObjectEntry(true));

		Assert.assertNotNull(_getObjectEntry(false));

		_mockGet(_ACCOUNT_ENTRY_EXTERNAL_REFERENCE_CODE);

		Assert.assertNotNull(_getObjectEntry(true));
	}

	@Test
	public void testUpdateObjectEntry() throws Exception {
		_setUpAccountEntryRestriction();

		_mockGet(RandomTestUtil.randomString());

		_assertMustHavePermission(
			ActionKeys.UPDATE,
			() -> _updateObjectEntry(Collections.emptyMap()));

		_mockGet(_ACCOUNT_ENTRY_EXTERNAL_REFERENCE_CODE);

		_assertMustHavePermission(
			ActionKeys.UPDATE,
			() -> _updateObjectEntry(
				Collections.singletonMap(
					_OBJECT_FIELD_NAME, RandomTestUtil.randomString())));

		Assert.assertNotNull(_updateObjectEntry(Collections.emptyMap()));

		Mockito.verify(
			_objectEntryManagerHttp
		).patch(
			Mockito.anyLong(), Mockito.anyLong(), Mockito.anyString(),
			Mockito.any()
		);
	}

	private ObjectEntry _addObjectEntry(
			String accountEntryExternalReferenceCode)
		throws Exception {

		return _salesforceObjectEntryManagerImpl.addObjectEntry(
			Mockito.mock(DTOConverterContext.class),
			_mockObjectDefinition(true),
			_createObjectEntry(
				Collections.singletonMap(
					_OBJECT_FIELD_NAME, accountEntryExternalReferenceCode)),
			RandomTestUtil.randomString());
	}

	private void _assertMustHavePermission(
		String actionId, ThrowingRunnable throwingRunnable) {

		PrincipalException.MustHavePermission principalException =
			Assert.assertThrows(
				PrincipalException.MustHavePermission.class, throwingRunnable);

		Assert.assertArrayEquals(
			new String[] {actionId}, principalException.actionId);
	}

	private ObjectEntry _createObjectEntry(Map<String, Object> properties) {
		ObjectEntry objectEntry = new ObjectEntry();

		objectEntry.setProperties(() -> properties);

		return objectEntry;
	}

	private void _deleteObjectEntry() throws Exception {
		_salesforceObjectEntryManagerImpl.deleteObjectEntry(
			RandomTestUtil.randomLong(),
			Mockito.mock(DTOConverterContext.class),
			RandomTestUtil.randomString(), _mockObjectDefinition(true),
			RandomTestUtil.randomString());
	}

	private ObjectEntry _getObjectEntry(boolean accountEntryRestricted)
		throws Exception {

		return _salesforceObjectEntryManagerImpl.getObjectEntry(
			RandomTestUtil.randomLong(),
			Mockito.mock(DTOConverterContext.class),
			RandomTestUtil.randomString(),
			_mockObjectDefinition(accountEntryRestricted),
			RandomTestUtil.randomString());
	}

	private AccountEntry _mockAccountEntry(String externalReferenceCode) {
		AccountEntry accountEntry = Mockito.mock(AccountEntry.class);

		Mockito.when(
			accountEntry.getExternalReferenceCode()
		).thenReturn(
			externalReferenceCode
		);

		return accountEntry;
	}

	private void _mockGet(String accountEntryExternalReferenceCode) {
		JSONObject jsonObject = _jsonFactory.createJSONObject();

		jsonObject.put(
			_OBJECT_FIELD_EXTERNAL_REFERENCE_CODE,
			accountEntryExternalReferenceCode);

		Mockito.when(
			_objectEntryManagerHttp.get(
				Mockito.anyLong(), Mockito.anyLong(), Mockito.anyString())
		).thenReturn(
			jsonObject
		);
	}

	private ObjectDefinition _mockObjectDefinition(
		boolean accountEntryRestricted) {

		ObjectDefinition objectDefinition = Mockito.mock(
			ObjectDefinition.class);

		Mockito.when(
			objectDefinition.getExternalReferenceCode()
		).thenReturn(
			RandomTestUtil.randomString()
		);

		Mockito.when(
			objectDefinition.isAccountEntryRestricted()
		).thenReturn(
			accountEntryRestricted
		);

		return objectDefinition;
	}

	private void _setUpAccountEntryLocalService() {
		ReflectionTestUtil.setFieldValue(
			_salesforceObjectEntryManagerImpl, "_accountEntryLocalService",
			_accountEntryLocalService);
	}

	private void _setUpAccountEntryRestriction() throws Exception {
		List<AccountEntry> accountEntries = Collections.singletonList(
			_mockAccountEntry(_ACCOUNT_ENTRY_EXTERNAL_REFERENCE_CODE));

		Mockito.when(
			_accountEntryLocalService.getUserAccountEntries(
				Mockito.anyLong(), Mockito.anyLong(), Mockito.any(),
				Mockito.any(), Mockito.anyInt(), Mockito.anyInt(),
				Mockito.anyInt())
		).thenReturn(
			accountEntries
		);

		Mockito.when(
			_inlineSQLHelper.isEnabled(Mockito.anyLong(), Mockito.anyLong())
		).thenReturn(
			true
		);

		ObjectField objectField = Mockito.mock(ObjectField.class);

		Mockito.when(
			objectField.getExternalReferenceCode()
		).thenReturn(
			_OBJECT_FIELD_EXTERNAL_REFERENCE_CODE
		);

		Mockito.when(
			objectField.getName()
		).thenReturn(
			_OBJECT_FIELD_NAME
		);

		Mockito.when(
			_objectFieldLocalService.getObjectField(Mockito.anyLong())
		).thenReturn(
			objectField
		);

		Mockito.when(
			_objectFieldLocalService.getObjectFields(Mockito.anyLong())
		).thenReturn(
			Collections.singletonList(objectField)
		);

		ReflectionTestUtil.setFieldValue(
			_salesforceObjectEntryManagerImpl, "objectFieldLocalService",
			_objectFieldLocalService);

		ObjectFieldBusinessTypeRegistry objectFieldBusinessTypeRegistry =
			Mockito.mock(ObjectFieldBusinessTypeRegistry.class);

		ObjectFieldBusinessType objectFieldBusinessType = Mockito.mock(
			ObjectFieldBusinessType.class);

		Mockito.when(
			objectFieldBusinessType.getValue(
				Mockito.any(), Mockito.any(), Mockito.anyLong(), Mockito.any())
		).thenAnswer(
			invocationOnMock -> {
				Map<String, Object> values = invocationOnMock.getArgument(3);

				return values.get(_OBJECT_FIELD_NAME);
			}
		);

		Mockito.when(
			objectFieldBusinessTypeRegistry.getObjectFieldBusinessType(
				Mockito.any())
		).thenReturn(
			objectFieldBusinessType
		);

		ReflectionTestUtil.setFieldValue(
			_salesforceObjectEntryManagerImpl,
			"objectFieldBusinessTypeRegistry", objectFieldBusinessTypeRegistry);

		ReflectionTestUtil.setFieldValue(
			_salesforceObjectEntryManagerImpl, "jsonFactory", _jsonFactory);
	}

	private void _setUpFilterFactory() {
		ReflectionTestUtil.setFieldValue(
			_salesforceObjectEntryManagerImpl, "_filterFactory",
			Mockito.mock(FilterFactory.class));
	}

	private void _setUpInlineSQLHelper() {
		ReflectionTestUtil.setFieldValue(
			_salesforceObjectEntryManagerImpl, "_inlineSQLHelper",
			_inlineSQLHelper);
	}

	private void _setUpModelResourcePermissionRegistryUtilMockedStatic() {
		ModelResourcePermission<?> modelResourcePermission = Mockito.mock(
			ModelResourcePermission.class);

		Mockito.doReturn(
			Mockito.mock(PortletResourcePermission.class)
		).when(
			modelResourcePermission
		).getPortletResourcePermission();

		_modelResourcePermissionRegistryUtilMockedStatic.when(
			() ->
				ModelResourcePermissionRegistryUtil.getModelResourcePermission(
					Mockito.any())
		).thenReturn(
			modelResourcePermission
		);
	}

	private void _setUpObjectEntryManagerHttp() {
		ReflectionTestUtil.setFieldValue(
			_salesforceObjectEntryManagerImpl, "_objectEntryManagerHttp",
			_objectEntryManagerHttp);
	}

	private void _setUpObjectFieldLocalService() {
		ReflectionTestUtil.setFieldValue(
			_salesforceObjectEntryManagerImpl, "_objectFieldLocalService",
			_objectFieldLocalService);
	}

	private void _setUpObjectScopeProviderRegistry() {
		ObjectScopeProviderRegistry objectScopeProviderRegistry = Mockito.mock(
			ObjectScopeProviderRegistry.class);

		Mockito.when(
			objectScopeProviderRegistry.getObjectScopeProvider(Mockito.any())
		).thenReturn(
			Mockito.mock(ObjectScopeProvider.class)
		);

		ReflectionTestUtil.setFieldValue(
			_salesforceObjectEntryManagerImpl, "objectScopeProviderRegistry",
			objectScopeProviderRegistry);
	}

	private void _setUpPermissionCheckerFactory() {
		ReflectionTestUtil.setFieldValue(
			_salesforceObjectEntryManagerImpl, "permissionCheckerFactory",
			Mockito.mock(PermissionCheckerFactory.class));
	}

	private void _testGetObjectEntriesWithAccountEntryRestriction()
		throws Exception {

		List<AccountEntry> accountEntries = Arrays.asList(
			_mockAccountEntry("test's"), _mockAccountEntry("test\\"));

		Mockito.when(
			_accountEntryLocalService.getUserAccountEntries(
				Mockito.anyLong(), Mockito.anyLong(), Mockito.any(),
				Mockito.any(), Mockito.anyInt(), Mockito.anyInt(),
				Mockito.anyInt())
		).thenReturn(
			accountEntries
		);

		Mockito.when(
			_inlineSQLHelper.isEnabled(Mockito.anyLong(), Mockito.anyLong())
		).thenReturn(
			true
		);

		ObjectField objectField = Mockito.mock(ObjectField.class);

		Mockito.when(
			objectField.getExternalReferenceCode()
		).thenReturn(
			RandomTestUtil.randomString()
		);

		Mockito.when(
			_objectFieldLocalService.getObjectField(Mockito.anyLong())
		).thenReturn(
			objectField
		);

		ObjectDefinition objectDefinition = _mockObjectDefinition(true);

		_salesforceObjectEntryManagerImpl.getObjectEntries(
			RandomTestUtil.randomLong(), objectDefinition,
			RandomTestUtil.randomString(), null,
			Mockito.mock(DTOConverterContext.class), null, Pagination.of(1, 20),
			null, null);

		_httpComponentsUtilMockedStatic.verify(
			() -> HttpComponentsUtil.addParameter(
				"query", "q",
				StringBundler.concat(
					"SELECT FIELDS(ALL) FROM ",
					objectDefinition.getExternalReferenceCode(), " WHERE ",
					objectField.getExternalReferenceCode(),
					" IN ('test\\'s', 'test\\\\') LIMIT 20 OFFSET 0")));
	}

	private void _testGetObjectEntriesWithSearch(
			String expectedSearch, String search)
		throws Exception {

		ObjectDefinition objectDefinition = _mockObjectDefinition(false);

		_salesforceObjectEntryManagerImpl.getObjectEntries(
			RandomTestUtil.randomLong(), objectDefinition,
			RandomTestUtil.randomString(), null,
			Mockito.mock(DTOConverterContext.class), null, Pagination.of(1, 20),
			search, null);

		_httpComponentsUtilMockedStatic.verify(
			() -> HttpComponentsUtil.addParameter(
				"search", "q",
				StringBundler.concat(
					"FIND {`", expectedSearch, "`} IN ALL FIELDS RETURNING ",
					objectDefinition.getExternalReferenceCode(),
					"(FIELDS(ALL) LIMIT 20 OFFSET 0)")));
	}

	private ObjectEntry _updateObjectEntry(Map<String, Object> properties)
		throws Exception {

		return _salesforceObjectEntryManagerImpl.updateObjectEntry(
			RandomTestUtil.randomLong(),
			Mockito.mock(DTOConverterContext.class),
			RandomTestUtil.randomString(), _mockObjectDefinition(true),
			_createObjectEntry(properties), RandomTestUtil.randomString());
	}

	private static final String _ACCOUNT_ENTRY_EXTERNAL_REFERENCE_CODE =
		RandomTestUtil.randomString();

	private static final String _OBJECT_FIELD_EXTERNAL_REFERENCE_CODE =
		RandomTestUtil.randomString();

	private static final String _OBJECT_FIELD_NAME =
		RandomTestUtil.randomString();

	private final AccountEntryLocalService _accountEntryLocalService =
		Mockito.mock(AccountEntryLocalService.class);
	private final MockedStatic<HttpComponentsUtil>
		_httpComponentsUtilMockedStatic = Mockito.mockStatic(
			HttpComponentsUtil.class);
	private final InlineSQLHelper _inlineSQLHelper = Mockito.mock(
		InlineSQLHelper.class);
	private final JSONFactory _jsonFactory = new JSONFactoryImpl();
	private final MockedStatic<ModelResourcePermissionRegistryUtil>
		_modelResourcePermissionRegistryUtilMockedStatic = Mockito.mockStatic(
			ModelResourcePermissionRegistryUtil.class);
	private final ObjectEntryManagerHttp _objectEntryManagerHttp = Mockito.mock(
		ObjectEntryManagerHttp.class);
	private final ObjectFieldLocalService _objectFieldLocalService =
		Mockito.mock(ObjectFieldLocalService.class);
	private final SalesforceObjectEntryManagerImpl
		_salesforceObjectEntryManagerImpl =
			new SalesforceObjectEntryManagerImpl();

}