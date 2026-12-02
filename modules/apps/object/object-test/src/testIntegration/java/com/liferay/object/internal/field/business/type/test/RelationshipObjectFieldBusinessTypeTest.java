/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.internal.field.business.type.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.commerce.product.model.CPDefinition;
import com.liferay.commerce.product.model.CommerceCatalog;
import com.liferay.commerce.product.service.CPDefinitionLocalService;
import com.liferay.commerce.product.service.CommerceCatalogLocalService;
import com.liferay.commerce.product.test.util.CPTestUtil;
import com.liferay.object.constants.ObjectDefinitionConstants;
import com.liferay.object.constants.ObjectFieldConstants;
import com.liferay.object.constants.ObjectFieldSettingConstants;
import com.liferay.object.constants.ObjectRelationshipConstants;
import com.liferay.object.exception.ObjectEntryValuesException;
import com.liferay.object.field.business.type.ObjectFieldBusinessType;
import com.liferay.object.field.business.type.ObjectFieldBusinessTypeRegistry;
import com.liferay.object.field.setting.util.ObjectFieldSettingUtil;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectField;
import com.liferay.object.model.ObjectRelationship;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectFieldLocalService;
import com.liferay.object.service.ObjectRelationshipLocalService;
import com.liferay.object.service.test.system.TestSystemObjectDefinitionManager;
import com.liferay.object.system.SystemObjectDefinitionManager;
import com.liferay.object.test.util.ObjectDefinitionTestUtil;
import com.liferay.object.test.util.ObjectRelationshipTestUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.test.AssertUtils;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.vulcan.util.LocalizedMapUtil;

import java.util.Collections;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.ServiceRegistration;

/**
 * @author Carolina Barbosa
 */
@RunWith(Arquillian.class)
public class RelationshipObjectFieldBusinessTypeTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_objectFieldBusinessType =
			_objectFieldBusinessTypeRegistry.getObjectFieldBusinessType(
				ObjectFieldConstants.BUSINESS_TYPE_RELATIONSHIP);
	}

	@FeatureFlag("LPD-108620")
	@Test
	public void testGetValue() throws Exception {
		_testGetValue(ObjectRelationshipConstants.TYPE_ONE_TO_MANY);
		_testGetValue(ObjectRelationshipConstants.TYPE_ONE_TO_ONE);
		_testGetValueWithoutSystemObjectDefinitionManager();
	}

	private void _testGetValue(String type) throws Exception {
		ObjectRelationship objectRelationship =
			ObjectRelationshipTestUtil.addObjectRelationship(
				_objectRelationshipLocalService,
				_objectDefinitionLocalService.
					fetchObjectDefinitionByExternalReferenceCode(
						"L_COMMERCE_PRODUCT_DEFINITION",
						TestPropsValues.getCompanyId()),
				ObjectDefinitionTestUtil.publishObjectDefinition(),
				ObjectRelationshipConstants.DELETION_TYPE_CASCADE,
				StringUtil.randomId(), type);

		ObjectField objectField = _objectFieldLocalService.fetchObjectField(
			objectRelationship.getObjectFieldId2());

		long value = GetterUtil.getLong(
			_objectFieldBusinessType.getValue(
				null, objectField, TestPropsValues.getUserId(),
				HashMapBuilder.<String, Object>put(
					objectField.getName(),
					() -> {
						CommerceCatalog commerceCatalog =
							_commerceCatalogLocalService.addCommerceCatalog(
								null, RandomTestUtil.randomString(),
								RandomTestUtil.randomString(),
								LocaleUtil.US.getDisplayLanguage(),
								ServiceContextTestUtil.getServiceContext(
									TestPropsValues.getGroupId()));

						CPDefinition cpDefinition = CPTestUtil.addCPDefinition(
							commerceCatalog.getGroupId());

						return cpDefinition.getCPDefinitionId();
					}
				).build()));

		Assert.assertNotNull(
			_cpDefinitionLocalService.fetchCPDefinitionByCProductId(
				value, false));
	}

	@TestInfo("LPD-118692")
	private void _testGetValueWithoutSystemObjectDefinitionManager()
		throws Exception {

		String name = ObjectDefinitionTestUtil.getRandomName();

		ObjectDefinition systemObjectDefinition =
			ObjectDefinitionTestUtil.addUnmodifiableSystemObjectDefinition(
				null, TestPropsValues.getUserId(), name, null,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				name, null, null,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				ObjectDefinitionConstants.SCOPE_COMPANY, null, 1,
				Collections.emptyList());

		Bundle bundle = FrameworkUtil.getBundle(
			RelationshipObjectFieldBusinessTypeTest.class);

		BundleContext bundleContext = bundle.getBundleContext();

		ServiceRegistration<SystemObjectDefinitionManager> serviceRegistration =
			bundleContext.registerService(
				SystemObjectDefinitionManager.class,
				new TestSystemObjectDefinitionManager(
					systemObjectDefinition.getModelClass(),
					systemObjectDefinition.getName(),
					StringBundler.concat(
						"/o/", RandomTestUtil.randomString(), StringPool.SLASH,
						RandomTestUtil.randomString())),
				null);

		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition();

		try {
			ObjectRelationship objectRelationship =
				ObjectRelationshipTestUtil.addObjectRelationship(
					_objectRelationshipLocalService, systemObjectDefinition,
					objectDefinition);

			serviceRegistration.unregister();

			serviceRegistration = null;

			ObjectField objectField = _objectFieldLocalService.fetchObjectField(
				objectRelationship.getObjectFieldId2());

			long primaryKey = RandomTestUtil.randomLong();

			Assert.assertEquals(
				primaryKey,
				_objectFieldBusinessType.getValue(
					null, objectField, TestPropsValues.getUserId(),
					HashMapBuilder.<String, Object>put(
						objectField.getName(), primaryKey
					).build()));

			String objectRelationshipERCObjectFieldName =
				ObjectFieldSettingUtil.getValue(
					ObjectFieldSettingConstants.
						NAME_OBJECT_RELATIONSHIP_ERC_OBJECT_FIELD_NAME,
					objectField);

			Assert.assertEquals(
				primaryKey,
				_objectFieldBusinessType.getValue(
					null, objectField, TestPropsValues.getUserId(),
					HashMapBuilder.<String, Object>put(
						objectField.getName(), primaryKey
					).put(
						objectRelationshipERCObjectFieldName, StringPool.BLANK
					).build()));

			AssertUtils.assertFailure(
				ObjectEntryValuesException.NoSuchRelatedObjectEntry.class,
				"The value for " + objectField.getName() + " does not exist",
				() -> _objectFieldBusinessType.getValue(
					null, objectField, TestPropsValues.getUserId(),
					HashMapBuilder.<String, Object>put(
						objectRelationshipERCObjectFieldName,
						RandomTestUtil.randomString()
					).build()));
		}
		finally {
			if (serviceRegistration != null) {
				serviceRegistration.unregister();
			}

			_objectDefinitionLocalService.deleteObjectDefinition(
				systemObjectDefinition);
			_objectDefinitionLocalService.deleteObjectDefinition(
				objectDefinition);
		}
	}

	@Inject
	private CommerceCatalogLocalService _commerceCatalogLocalService;

	@Inject
	private CPDefinitionLocalService _cpDefinitionLocalService;

	@Inject
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	private ObjectFieldBusinessType _objectFieldBusinessType;

	@Inject
	private ObjectFieldBusinessTypeRegistry _objectFieldBusinessTypeRegistry;

	@Inject
	private ObjectFieldLocalService _objectFieldLocalService;

	@Inject
	private ObjectRelationshipLocalService _objectRelationshipLocalService;

}