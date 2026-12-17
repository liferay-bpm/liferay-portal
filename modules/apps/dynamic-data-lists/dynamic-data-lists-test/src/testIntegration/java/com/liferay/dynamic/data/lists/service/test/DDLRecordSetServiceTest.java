/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.dynamic.data.lists.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.dynamic.data.lists.constants.DDLActionKeys;
import com.liferay.dynamic.data.lists.constants.DDLConstants;
import com.liferay.dynamic.data.lists.constants.DDLRecordSetConstants;
import com.liferay.dynamic.data.lists.exception.RecordSetDDMStructureIdException;
import com.liferay.dynamic.data.lists.helper.DDLRecordSetTestHelper;
import com.liferay.dynamic.data.lists.model.DDLRecordSet;
import com.liferay.dynamic.data.lists.model.DDLRecordSetVersion;
import com.liferay.dynamic.data.lists.service.DDLRecordSetLocalServiceUtil;
import com.liferay.dynamic.data.lists.service.DDLRecordSetServiceUtil;
import com.liferay.dynamic.data.lists.service.persistence.DDLRecordSetVersionUtil;
import com.liferay.dynamic.data.mapping.model.DDMForm;
import com.liferay.dynamic.data.mapping.model.DDMStructure;
import com.liferay.dynamic.data.mapping.storage.StorageType;
import com.liferay.dynamic.data.mapping.test.util.DDMFormTestUtil;
import com.liferay.dynamic.data.mapping.test.util.DDMStructureTestHelper;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.RoleConstants;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.ResourceActionsUtil;
import com.liferay.portal.kernel.service.RoleLocalServiceUtil;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserLocalServiceUtil;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.TransactionTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.function.ThrowingRunnable;
import org.junit.runner.RunWith;

/**
 * @author Rafael Praxedes
 */
@RunWith(Arquillian.class)
public class DDLRecordSetServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		_ddmStructureTestHelper = new DDMStructureTestHelper(
			PortalUtil.getClassNameId(DDLRecordSet.class), _group);

		_ddlRecordSetTestHelper = new DDLRecordSetTestHelper(_group);
	}

	@Test
	public void testAddRecordSetCreatesRecordSetVersion() throws Exception {
		DDMForm ddmStructureDDMForm = DDMFormTestUtil.createDDMForm("Field");

		DDLRecordSet ddlRecordSet = addRecordSet(
			ddmStructureDDMForm, StorageType.DEFAULT.toString());

		Assert.assertEquals(
			DDLRecordSetConstants.VERSION_DEFAULT, ddlRecordSet.getVersion());

		DDLRecordSetVersion ddlRecordSetVersion =
			ddlRecordSet.getRecordSetVersion();

		Assert.assertEquals(
			DDLRecordSetConstants.VERSION_DEFAULT,
			ddlRecordSetVersion.getVersion());

		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		RoleTestUtil.addResourcePermission(
			role, DDLConstants.RESOURCE_NAME, ResourceConstants.SCOPE_GROUP,
			String.valueOf(_group.getGroupId()), DDLActionKeys.ADD_RECORD_SET);

		User user = UserTestUtil.addUser();

		RoleLocalServiceUtil.addUserRole(user.getUserId(), role);

		DDMStructure ddmStructure = _ddmStructureTestHelper.addStructure(
			DDMFormTestUtil.createDDMForm("Field"),
			StorageType.DEFAULT.toString());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user)) {

			Assert.assertThrows(
				RecordSetDDMStructureIdException.class, () -> _addRecordSet(0));

			_assertMustHaveViewPermission(
				() -> _addRecordSet(ddmStructure.getStructureId()));

			_addDDMStructureViewPermission(role);

			ddlRecordSet = _addRecordSet(ddmStructure.getStructureId());

			Assert.assertEquals(
				ddmStructure.getStructureId(),
				ddlRecordSet.getDDMStructureId());
		}

		UserLocalServiceUtil.deleteUser(user);

		RoleLocalServiceUtil.deleteRole(role);
	}

	@Test
	public void testAddRecordSetWithFailStorage() throws Exception {
		DDMForm ddmStructureDDMForm = DDMFormTestUtil.createDDMForm("Field");

		DDLRecordSet ddlRecordSet = addRecordSet(
			ddmStructureDDMForm, StorageType.DEFAULT.toString());

		DDMStructure ddmStructure = ddlRecordSet.getDDMStructure();

		Assert.assertEquals(
			ddmStructure.getStorageType(), StorageType.DEFAULT.toString());
	}

	@Test
	public void testDeleteRecordSetDeletesRecordSetVersions() throws Exception {
		DDMForm ddmStructureDDMForm = DDMFormTestUtil.createDDMForm("Field");

		DDLRecordSet ddlRecordSet = addRecordSet(
			ddmStructureDDMForm, StorageType.DEFAULT.toString());

		DDLRecordSetLocalServiceUtil.deleteRecordSet(
			ddlRecordSet.getRecordSetId());

		int actualCount = TransactionTestUtil.invoke(
			DDLRecordSetVersionUtil.getPersistence(),
			ddlRecordSetVersionPersistence ->
				ddlRecordSetVersionPersistence.countByRecordSetId(
					ddlRecordSet.getRecordSetId()));

		Assert.assertEquals(0, actualCount);
	}

	@Test
	public void testDraftVersionCombinedWithApprovedVersion() throws Exception {
		DDMForm ddmStructureDDMForm = DDMFormTestUtil.createDDMForm("Field");

		DDMStructure ddmStructure = _ddmStructureTestHelper.addStructure(
			ddmStructureDDMForm, StorageType.DEFAULT.toString());

		Map<Locale, String> nameMap = HashMapBuilder.put(
			LocaleUtil.US, RandomTestUtil.randomString()
		).build();

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_group.getGroupId());

		serviceContext.setAttribute("status", WorkflowConstants.STATUS_DRAFT);

		DDLRecordSet recordSet = DDLRecordSetLocalServiceUtil.addRecordSet(
			TestPropsValues.getUserId(), _group.getGroupId(),
			ddmStructure.getStructureId(), null, nameMap, null,
			DDLRecordSetConstants.MIN_DISPLAY_ROWS_DEFAULT,
			DDLRecordSetConstants.SCOPE_FORMS, serviceContext);

		long recordSetId = recordSet.getRecordSetId();

		DDLRecordSetVersion recordSetVersion = recordSet.getRecordSetVersion();

		Assert.assertEquals(
			WorkflowConstants.STATUS_DRAFT, recordSetVersion.getStatus());
		Assert.assertEquals(
			recordSet.getVersion(), recordSetVersion.getVersion());

		serviceContext = ServiceContextTestUtil.getServiceContext(
			_group.getGroupId());

		recordSet = DDLRecordSetLocalServiceUtil.updateRecordSet(
			recordSetId, ddmStructure.getStructureId(), nameMap, null,
			DDLRecordSetConstants.MIN_DISPLAY_ROWS_DEFAULT, serviceContext);

		recordSetVersion = recordSet.getRecordSetVersion();

		Assert.assertEquals(
			WorkflowConstants.STATUS_APPROVED, recordSetVersion.getStatus());
		Assert.assertEquals(
			recordSet.getVersion(), recordSetVersion.getVersion());

		List<DDLRecordSetVersion> ddlRecordSetVersions = _getRecordSetVersions(
			recordSetId);

		Assert.assertEquals(
			ddlRecordSetVersions.toString(), 2, ddlRecordSetVersions.size());

		serviceContext = ServiceContextTestUtil.getServiceContext(
			_group.getGroupId());

		serviceContext.setAttribute("status", WorkflowConstants.STATUS_DRAFT);

		recordSet = DDLRecordSetLocalServiceUtil.updateRecordSet(
			recordSetId, ddmStructure.getStructureId(), nameMap, null,
			DDLRecordSetConstants.MIN_DISPLAY_ROWS_DEFAULT, serviceContext);

		recordSetVersion = recordSet.getRecordSetVersion();

		Assert.assertEquals(
			WorkflowConstants.STATUS_DRAFT, recordSetVersion.getStatus());
		Assert.assertEquals(
			recordSet.getVersion(), recordSetVersion.getVersion());

		ddlRecordSetVersions = _getRecordSetVersions(recordSetId);

		Assert.assertEquals(
			ddlRecordSetVersions.toString(), 3, ddlRecordSetVersions.size());
	}

	@Test
	public void testUpdateDraftVersion() throws Exception {
		DDMForm ddmStructureDDMForm = DDMFormTestUtil.createDDMForm("Field");

		DDMStructure ddmStructure = _ddmStructureTestHelper.addStructure(
			ddmStructureDDMForm, StorageType.DEFAULT.toString());

		Map<Locale, String> nameMap = HashMapBuilder.put(
			LocaleUtil.US, RandomTestUtil.randomString()
		).build();

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_group.getGroupId());

		serviceContext.setAttribute("status", WorkflowConstants.STATUS_DRAFT);

		DDLRecordSet recordSet = DDLRecordSetLocalServiceUtil.addRecordSet(
			TestPropsValues.getUserId(), _group.getGroupId(),
			ddmStructure.getStructureId(), null, nameMap, null,
			DDLRecordSetConstants.MIN_DISPLAY_ROWS_DEFAULT,
			DDLRecordSetConstants.SCOPE_FORMS, serviceContext);

		long recordSetId = recordSet.getRecordSetId();

		DDLRecordSetVersion recordSetVersion = recordSet.getRecordSetVersion();

		Assert.assertEquals(
			WorkflowConstants.STATUS_DRAFT, recordSetVersion.getStatus());
		Assert.assertEquals(
			recordSet.getVersion(), recordSetVersion.getVersion());

		recordSet = DDLRecordSetLocalServiceUtil.updateRecordSet(
			recordSetId, ddmStructure.getStructureId(), nameMap, null,
			DDLRecordSetConstants.MIN_DISPLAY_ROWS_DEFAULT, serviceContext);

		recordSetVersion = recordSet.getRecordSetVersion();

		Assert.assertEquals(
			WorkflowConstants.STATUS_DRAFT, recordSetVersion.getStatus());
		Assert.assertEquals(
			recordSet.getVersion(), recordSetVersion.getVersion());

		List<DDLRecordSetVersion> ddlRecordSetVersions = _getRecordSetVersions(
			recordSetId);

		Assert.assertEquals(
			ddlRecordSetVersions.toString(), 1, ddlRecordSetVersions.size());
	}

	@Test
	public void testUpdateRecordSetCreatesMajorRecordSetVersion()
		throws Exception {

		DDMForm ddmStructureDDMForm = DDMFormTestUtil.createDDMForm("Field");

		DDLRecordSet ddlRecordSet = addRecordSet(
			ddmStructureDDMForm, StorageType.DEFAULT.toString());

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_group.getGroupId());

		serviceContext.setAttribute("majorVersion", Boolean.TRUE);

		DDLRecordSet updatedDDLRecordSet =
			DDLRecordSetLocalServiceUtil.updateRecordSet(
				ddlRecordSet.getRecordSetId(), ddlRecordSet.getDDMStructureId(),
				ddlRecordSet.getNameMap(), null,
				DDLRecordSetConstants.MIN_DISPLAY_ROWS_DEFAULT, serviceContext);

		Assert.assertEquals("2.0", updatedDDLRecordSet.getVersion());
	}

	@Test
	public void testUpdateRecordSetCreatesRecordSetVersion() throws Exception {
		DDMForm ddmStructureDDMForm = DDMFormTestUtil.createDDMForm("Field");

		DDLRecordSet ddlRecordSet = addRecordSet(
			ddmStructureDDMForm, StorageType.DEFAULT.toString());

		DDLRecordSet updatedDDLRecordSet =
			_ddlRecordSetTestHelper.updateRecordSet(
				ddlRecordSet.getRecordSetId(), ddlRecordSet.getDDMStructure());

		Assert.assertEquals("1.1", updatedDDLRecordSet.getVersion());

		DDLRecordSetVersion ddlRecordSetVersion =
			updatedDDLRecordSet.getRecordSetVersion();

		Assert.assertEquals(
			updatedDDLRecordSet.getVersion(), ddlRecordSetVersion.getVersion());

		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		RoleTestUtil.addResourcePermission(
			role, DDLRecordSet.class.getName(), ResourceConstants.SCOPE_GROUP,
			String.valueOf(_group.getGroupId()), ActionKeys.UPDATE);

		User user = UserTestUtil.addUser();

		RoleLocalServiceUtil.addUserRole(user.getUserId(), role);

		DDMStructure ddmStructure = _ddmStructureTestHelper.addStructure(
			DDMFormTestUtil.createDDMForm("Field"),
			StorageType.DEFAULT.toString());

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_group.getGroupId());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user)) {

			_assertMustHaveViewPermission(
				() -> DDLRecordSetServiceUtil.updateRecordSet(
					_group.getGroupId(), ddmStructure.getStructureId(),
					ddlRecordSet.getRecordSetKey(), ddlRecordSet.getNameMap(),
					null, DDLRecordSetConstants.MIN_DISPLAY_ROWS_DEFAULT,
					serviceContext));
			_assertMustHaveViewPermission(
				() -> DDLRecordSetServiceUtil.updateRecordSet(
					ddlRecordSet.getRecordSetId(),
					ddmStructure.getStructureId(), ddlRecordSet.getNameMap(),
					null, DDLRecordSetConstants.MIN_DISPLAY_ROWS_DEFAULT,
					serviceContext));

			updatedDDLRecordSet = DDLRecordSetServiceUtil.updateRecordSet(
				_group.getGroupId(), ddlRecordSet.getDDMStructureId(),
				ddlRecordSet.getRecordSetKey(), ddlRecordSet.getNameMap(), null,
				DDLRecordSetConstants.MIN_DISPLAY_ROWS_DEFAULT, serviceContext);

			Assert.assertEquals(
				ddlRecordSet.getDDMStructureId(),
				updatedDDLRecordSet.getDDMStructureId());

			updatedDDLRecordSet = DDLRecordSetServiceUtil.updateRecordSet(
				ddlRecordSet.getRecordSetId(), ddlRecordSet.getDDMStructureId(),
				ddlRecordSet.getNameMap(), null,
				DDLRecordSetConstants.MIN_DISPLAY_ROWS_DEFAULT, serviceContext);

			Assert.assertEquals(
				ddlRecordSet.getDDMStructureId(),
				updatedDDLRecordSet.getDDMStructureId());

			_addDDMStructureViewPermission(role);

			updatedDDLRecordSet = DDLRecordSetServiceUtil.updateRecordSet(
				ddlRecordSet.getRecordSetId(), ddmStructure.getStructureId(),
				ddlRecordSet.getNameMap(), null,
				DDLRecordSetConstants.MIN_DISPLAY_ROWS_DEFAULT, serviceContext);

			Assert.assertEquals(
				ddmStructure.getStructureId(),
				updatedDDLRecordSet.getDDMStructureId());
		}

		UserLocalServiceUtil.deleteUser(user);

		RoleLocalServiceUtil.deleteRole(role);
	}

	@Test
	public void testUpdateRecordSetWithFailStorage() throws Exception {
		DDMForm ddmStructureDDMForm = DDMFormTestUtil.createDDMForm("Field");

		DDLRecordSet ddlRecordSet = addRecordSet(
			ddmStructureDDMForm, StorageType.DEFAULT.toString());

		DDMStructure ddmStructure = ddlRecordSet.getDDMStructure();

		String storageAdpater = ddmStructure.getStorageType();

		DDMFormTestUtil.addTextDDMFormFields(ddmStructureDDMForm, "Name");

		ddlRecordSet = updateRecordSet(ddlRecordSet, ddmStructureDDMForm);

		ddmStructure = ddlRecordSet.getDDMStructure();

		Assert.assertEquals(storageAdpater, ddmStructure.getStorageType());
	}

	protected DDLRecordSet addRecordSet(
			DDMForm ddmStructureDDMForm, String storageType)
		throws Exception {

		DDMStructure ddmStructure = _ddmStructureTestHelper.addStructure(
			ddmStructureDDMForm, storageType);

		return _ddlRecordSetTestHelper.addRecordSet(ddmStructure);
	}

	protected DDLRecordSet updateRecordSet(
			DDLRecordSet ddlRecordSet, DDMForm ddmStructureDDMForm)
		throws Exception {

		DDMStructure ddmStructure = ddlRecordSet.getDDMStructure();

		ddmStructure = _ddmStructureTestHelper.updateStructure(
			ddmStructure.getStructureId(), ddmStructureDDMForm);

		return _ddlRecordSetTestHelper.updateRecordSet(
			ddlRecordSet.getRecordSetId(), ddmStructure);
	}

	private void _addDDMStructureViewPermission(Role role) throws Exception {
		RoleTestUtil.addResourcePermission(
			role,
			ResourceActionsUtil.getCompositeModelName(
				DDLRecordSet.class.getName(), DDMStructure.class.getName()),
			ResourceConstants.SCOPE_GROUP, String.valueOf(_group.getGroupId()),
			ActionKeys.VIEW);
	}

	private DDLRecordSet _addRecordSet(long ddmStructureId) throws Exception {
		return DDLRecordSetServiceUtil.addRecordSet(
			_group.getGroupId(), ddmStructureId, null,
			HashMapBuilder.put(
				LocaleUtil.US, RandomTestUtil.randomString()
			).build(),
			null, DDLRecordSetConstants.MIN_DISPLAY_ROWS_DEFAULT,
			DDLRecordSetConstants.SCOPE_DYNAMIC_DATA_LISTS,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));
	}

	private void _assertMustHaveViewPermission(
		ThrowingRunnable throwingRunnable) {

		PrincipalException.MustHavePermission principalException =
			Assert.assertThrows(
				PrincipalException.MustHavePermission.class, throwingRunnable);

		Assert.assertArrayEquals(
			new String[] {ActionKeys.VIEW}, principalException.actionId);
	}

	private List<DDLRecordSetVersion> _getRecordSetVersions(long recordSetId)
		throws Exception {

		return TransactionTestUtil.invoke(
			DDLRecordSetVersionUtil.getPersistence(),
			ddlRecordSetVersionPersistence ->
				ddlRecordSetVersionPersistence.findByRecordSetId(recordSetId));
	}

	private DDLRecordSetTestHelper _ddlRecordSetTestHelper;
	private DDMStructureTestHelper _ddmStructureTestHelper;

	@DeleteAfterTestRun
	private Group _group;

}