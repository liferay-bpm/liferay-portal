/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.storage.sugarcrm.internal.rest.manager.v1_0;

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
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.InlineSQLHelper;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactory;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermission;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermissionRegistryUtil;
import com.liferay.portal.kernel.security.permission.resource.PortletResourcePermission;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.URLCodec;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.portal.vulcan.dto.converter.DTOConverterContext;
import com.liferay.portal.vulcan.pagination.Page;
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
 * @author Maurice Sepe
 */
public class SugarCRMObjectEntryManagerImplTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		ReflectionTestUtil.setFieldValue(
			_sugarCRMObjectEntryManagerImpl, "_accountEntryLocalService",
			_accountEntryLocalService);

		Mockito.when(
			_filterFactory.create(Mockito.anyString(), Mockito.any())
		).thenReturn(
			_FILTER
		);

		ReflectionTestUtil.setFieldValue(
			_sugarCRMObjectEntryManagerImpl, "_filterFactory", _filterFactory);

		ReflectionTestUtil.setFieldValue(
			_sugarCRMObjectEntryManagerImpl, "_inlineSQLHelper",
			_inlineSQLHelper);

		JSONFactoryUtil jsonFactoryUtil = new JSONFactoryUtil();

		jsonFactoryUtil.setJSONFactory(_jsonFactory);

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

		ReflectionTestUtil.setFieldValue(
			_sugarCRMObjectEntryManagerImpl, "_objectEntryManagerHttp",
			_objectEntryManagerHttp);

		ReflectionTestUtil.setFieldValue(
			_sugarCRMObjectEntryManagerImpl, "objectFieldLocalService",
			_objectFieldLocalService);

		ObjectScopeProviderRegistry objectScopeProviderRegistry = Mockito.mock(
			ObjectScopeProviderRegistry.class);

		Mockito.when(
			objectScopeProviderRegistry.getObjectScopeProvider(Mockito.any())
		).thenReturn(
			Mockito.mock(ObjectScopeProvider.class)
		);

		ReflectionTestUtil.setFieldValue(
			_sugarCRMObjectEntryManagerImpl, "objectScopeProviderRegistry",
			objectScopeProviderRegistry);

		ReflectionTestUtil.setFieldValue(
			_sugarCRMObjectEntryManagerImpl, "permissionCheckerFactory",
			Mockito.mock(PermissionCheckerFactory.class));
	}

	@After
	public void tearDown() {
		_modelResourcePermissionRegistryUtilMockedStatic.close();
	}

	@Test
	public void testAddObjectEntry() throws Exception {
		_setUpAccountEntryRestriction(
			Collections.singletonList(
				_mockAccountEntry(_ACCOUNT_ENTRY_EXTERNAL_REFERENCE_CODE)));

		Mockito.when(
			_objectEntryManagerHttp.post(
				Mockito.anyLong(), Mockito.anyLong(), Mockito.anyString(),
				Mockito.any())
		).thenReturn(
			_jsonFactory.createJSONObject()
		);

		_assertMustHavePermission(
			ObjectActionKeys.ADD_OBJECT_ENTRY,
			() -> _addObjectEntry(RandomTestUtil.randomString()));

		Mockito.verifyNoInteractions(_objectEntryManagerHttp);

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
		_setUpAccountEntryRestriction(
			Collections.singletonList(
				_mockAccountEntry(_ACCOUNT_ENTRY_EXTERNAL_REFERENCE_CODE)));

		_mockGet(RandomTestUtil.randomString());

		_assertMustHavePermission(ActionKeys.DELETE, this::_deleteObjectEntry);

		Mockito.verify(
			_objectEntryManagerHttp, Mockito.never()
		).delete(
			Mockito.anyLong(), Mockito.anyLong(), Mockito.anyString()
		);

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
		String accountEntryExternalReferenceCode1 =
			RandomTestUtil.randomString();
		String accountEntryExternalReferenceCode2 =
			RandomTestUtil.randomString();

		_setUpAccountEntryRestriction(
			Arrays.asList(
				_mockAccountEntry(accountEntryExternalReferenceCode1),
				_mockAccountEntry(accountEntryExternalReferenceCode2)));

		Mockito.when(
			_objectEntryManagerHttp.get(
				Mockito.anyLong(), Mockito.anyLong(), Mockito.anyString())
		).thenReturn(
			JSONUtil.put("records", JSONUtil.putAll())
		);

		_sugarCRMObjectEntryManagerImpl.getObjectEntries(
			RandomTestUtil.randomLong(), _mockObjectDefinition(true),
			RandomTestUtil.randomString(), null,
			Mockito.mock(DTOConverterContext.class), null, Pagination.of(1, 20),
			null, null);

		ObjectEntryManagerHttp objectEntryManagerHttp = Mockito.verify(
			_objectEntryManagerHttp);

		objectEntryManagerHttp.get(
			Mockito.anyLong(), Mockito.anyLong(),
			Mockito.eq(
				StringBundler.concat(
					_OBJECT_DEFINITION_EXTERNAL_REFERENCE_CODE, "?&filter=[",
					_getAccountEntryFilter(
						accountEntryExternalReferenceCode1,
						accountEntryExternalReferenceCode2),
					"]&max_num=20&offset=0")));

		objectEntryManagerHttp = Mockito.verify(_objectEntryManagerHttp);

		objectEntryManagerHttp.get(
			Mockito.anyLong(), Mockito.anyLong(),
			Mockito.eq(
				StringBundler.concat(
					_OBJECT_DEFINITION_EXTERNAL_REFERENCE_CODE,
					"/count?&filter=[",
					_getAccountEntryFilter(
						accountEntryExternalReferenceCode1,
						accountEntryExternalReferenceCode2),
					"]")));

		_sugarCRMObjectEntryManagerImpl.getObjectEntries(
			RandomTestUtil.randomLong(), _mockObjectDefinition(true),
			RandomTestUtil.randomString(), null,
			Mockito.mock(DTOConverterContext.class),
			RandomTestUtil.randomString(), Pagination.of(1, 20), null, null);

		objectEntryManagerHttp = Mockito.verify(_objectEntryManagerHttp);

		objectEntryManagerHttp.get(
			Mockito.anyLong(), Mockito.anyLong(),
			Mockito.eq(
				StringBundler.concat(
					_OBJECT_DEFINITION_EXTERNAL_REFERENCE_CODE, "?&filter=[",
					_FILTER, ",",
					_getAccountEntryFilter(
						accountEntryExternalReferenceCode1,
						accountEntryExternalReferenceCode2),
					"]&max_num=20&offset=0")));

		objectEntryManagerHttp = Mockito.verify(_objectEntryManagerHttp);

		objectEntryManagerHttp.get(
			Mockito.anyLong(), Mockito.anyLong(),
			Mockito.eq(
				StringBundler.concat(
					_OBJECT_DEFINITION_EXTERNAL_REFERENCE_CODE,
					"/count?&filter=[", _FILTER, ",",
					_getAccountEntryFilter(
						accountEntryExternalReferenceCode1,
						accountEntryExternalReferenceCode2),
					"]")));

		_setUpAccountEntryRestriction(Collections.emptyList());

		Mockito.reset(_objectEntryManagerHttp);

		Page<ObjectEntry> objectEntriesPage =
			_sugarCRMObjectEntryManagerImpl.getObjectEntries(
				RandomTestUtil.randomLong(), _mockObjectDefinition(true),
				RandomTestUtil.randomString(), null,
				Mockito.mock(DTOConverterContext.class), null,
				Pagination.of(1, 20), null, null);

		Assert.assertEquals(0, objectEntriesPage.getTotalCount());

		Mockito.verifyNoInteractions(_objectEntryManagerHttp);
	}

	@Test
	public void testGetObjectEntry() throws Exception {
		_setUpAccountEntryRestriction(
			Collections.singletonList(
				_mockAccountEntry(_ACCOUNT_ENTRY_EXTERNAL_REFERENCE_CODE)));

		_mockGet(RandomTestUtil.randomString());

		_assertMustHavePermission(ActionKeys.VIEW, () -> _getObjectEntry(true));

		Assert.assertNotNull(_getObjectEntry(false));

		_mockGet(_ACCOUNT_ENTRY_EXTERNAL_REFERENCE_CODE);

		Assert.assertNotNull(_getObjectEntry(true));
	}

	@Test
	public void testUpdateObjectEntry() throws Exception {
		_setUpAccountEntryRestriction(
			Collections.singletonList(
				_mockAccountEntry(_ACCOUNT_ENTRY_EXTERNAL_REFERENCE_CODE)));

		Mockito.when(
			_objectEntryManagerHttp.put(
				Mockito.anyLong(), Mockito.anyLong(), Mockito.anyString(),
				Mockito.any())
		).thenReturn(
			_jsonFactory.createJSONObject()
		);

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

		Mockito.verify(
			_objectEntryManagerHttp, Mockito.never()
		).put(
			Mockito.anyLong(), Mockito.anyLong(), Mockito.anyString(),
			Mockito.any()
		);

		Assert.assertNotNull(_updateObjectEntry(Collections.emptyMap()));

		Mockito.verify(
			_objectEntryManagerHttp
		).put(
			Mockito.anyLong(), Mockito.anyLong(), Mockito.anyString(),
			Mockito.any()
		);
	}

	private ObjectEntry _addObjectEntry(
			String accountEntryExternalReferenceCode)
		throws Exception {

		return _sugarCRMObjectEntryManagerImpl.addObjectEntry(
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
		_sugarCRMObjectEntryManagerImpl.deleteObjectEntry(
			RandomTestUtil.randomLong(),
			Mockito.mock(DTOConverterContext.class),
			RandomTestUtil.randomString(), _mockObjectDefinition(true),
			RandomTestUtil.randomString());
	}

	private String _getAccountEntryFilter(
		String accountEntryExternalReferenceCode1,
		String accountEntryExternalReferenceCode2) {

		return URLCodec.encodeURL(
			StringBundler.concat(
				"{\"", _OBJECT_FIELD_EXTERNAL_REFERENCE_CODE, "\":{\"$in\":[\"",
				accountEntryExternalReferenceCode1, "\",\"",
				accountEntryExternalReferenceCode2, "\"]}}"));
	}

	private ObjectEntry _getObjectEntry(boolean accountEntryRestricted)
		throws Exception {

		return _sugarCRMObjectEntryManagerImpl.getObjectEntry(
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
		Mockito.when(
			_objectEntryManagerHttp.get(
				Mockito.anyLong(), Mockito.anyLong(), Mockito.anyString())
		).thenReturn(
			JSONUtil.put(
				_OBJECT_FIELD_EXTERNAL_REFERENCE_CODE,
				accountEntryExternalReferenceCode)
		);
	}

	private ObjectDefinition _mockObjectDefinition(
		boolean accountEntryRestricted) {

		ObjectDefinition objectDefinition = Mockito.mock(
			ObjectDefinition.class);

		Mockito.when(
			objectDefinition.getExternalReferenceCode()
		).thenReturn(
			_OBJECT_DEFINITION_EXTERNAL_REFERENCE_CODE
		);

		Mockito.when(
			objectDefinition.isAccountEntryRestricted()
		).thenReturn(
			accountEntryRestricted
		);

		return objectDefinition;
	}

	private void _setUpAccountEntryRestriction(
			List<AccountEntry> accountEntries)
		throws Exception {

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
			_sugarCRMObjectEntryManagerImpl, "jsonFactory", _jsonFactory);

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
			_sugarCRMObjectEntryManagerImpl, "objectFieldBusinessTypeRegistry",
			objectFieldBusinessTypeRegistry);
	}

	private ObjectEntry _updateObjectEntry(Map<String, Object> properties)
		throws Exception {

		return _sugarCRMObjectEntryManagerImpl.updateObjectEntry(
			RandomTestUtil.randomLong(),
			Mockito.mock(DTOConverterContext.class),
			RandomTestUtil.randomString(), _mockObjectDefinition(true),
			_createObjectEntry(properties), RandomTestUtil.randomString());
	}

	private static final String _ACCOUNT_ENTRY_EXTERNAL_REFERENCE_CODE =
		RandomTestUtil.randomString();

	private static final String _FILTER = RandomTestUtil.randomString();

	private static final String _OBJECT_DEFINITION_EXTERNAL_REFERENCE_CODE =
		RandomTestUtil.randomString();

	private static final String _OBJECT_FIELD_EXTERNAL_REFERENCE_CODE =
		RandomTestUtil.randomString();

	private static final String _OBJECT_FIELD_NAME =
		RandomTestUtil.randomString();

	private final AccountEntryLocalService _accountEntryLocalService =
		Mockito.mock(AccountEntryLocalService.class);
	private final FilterFactory<String> _filterFactory = Mockito.mock(
		FilterFactory.class);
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
	private final SugarCRMObjectEntryManagerImpl
		_sugarCRMObjectEntryManagerImpl = new SugarCRMObjectEntryManagerImpl();

}