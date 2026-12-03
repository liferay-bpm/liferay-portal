/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.admin.rest.resource.v1_0.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.object.admin.rest.client.dto.v1_0.ObjectField;
import com.liferay.object.admin.rest.client.dto.v1_0.ObjectRelationship;
import com.liferay.object.admin.rest.client.pagination.Page;
import com.liferay.object.admin.rest.client.problem.Problem;
import com.liferay.object.admin.rest.client.resource.v1_0.ObjectRelationshipResource;
import com.liferay.object.admin.rest.resource.v1_0.test.util.ObjectDefinitionTestUtil;
import com.liferay.object.constants.ObjectDefinitionConstants;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectRelationshipLocalService;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.test.AssertUtils;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.FeatureFlagTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.PropsValues;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.odata.entity.EntityField;
import com.liferay.portal.test.rule.Inject;

import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Ignore;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Javier Gamarra
 * @author Murilo Stodolni
 */
@RunWith(Arquillian.class)
public class ObjectRelationshipResourceTest
	extends BaseObjectRelationshipResourceTestCase {

	@Before
	@Override
	public void setUp() throws Exception {
		super.setUp();

		_objectDefinition1 =
			ObjectDefinitionTestUtil.addCustomObjectDefinition();
		_objectDefinition2 =
			ObjectDefinitionTestUtil.addCustomObjectDefinition();
	}

	@Ignore
	@Override
	@Test
	public void testGetObjectDefinitionByExternalReferenceCodeObjectRelationshipsPageWithFilterDateTimeEquals() {
	}

	@Override
	@Test
	public void testGetObjectDefinitionObjectRelationshipsPage()
		throws Exception {

		super.testGetObjectDefinitionObjectRelationshipsPage();

		ObjectRelationship randomObjectRelationship =
			randomObjectRelationship();

		String objectRelationshipLabel1 = RandomTestUtil.randomString();
		String objectRelationshipLabel2 = RandomTestUtil.randomString();

		randomObjectRelationship.setLabel(
			HashMapBuilder.put(
				LocaleUtil.BRAZIL.toLanguageTag(), objectRelationshipLabel1
			).put(
				LocaleUtil.US.toLanguageTag(), objectRelationshipLabel2
			).build());

		ObjectRelationship objectRelationship =
			testGetObjectDefinitionObjectRelationshipsPage_addObjectRelationship(
				testGetObjectDefinitionObjectRelationshipsPage_getObjectDefinitionId(),
				randomObjectRelationship);

		_testGetObjectDefinitionObjectRelationshipsPage(
			objectRelationship, LocaleUtil.BRAZIL, objectRelationshipLabel1);
		_testGetObjectDefinitionObjectRelationshipsPage(
			objectRelationship, LocaleUtil.BRAZIL,
			objectRelationship.getName());
		_testGetObjectDefinitionObjectRelationshipsPage(
			objectRelationship, LocaleUtil.US, objectRelationshipLabel2);
		_testGetObjectDefinitionObjectRelationshipsPage(
			objectRelationship, LocaleUtil.US, objectRelationship.getName());

		_testGetObjectDefinitionObjectRelationshipsPageWithPriority();
	}

	@Ignore
	@Override
	@Test
	public void testGetObjectDefinitionObjectRelationshipsPageWithFilterDateTimeEquals() {
	}

	@Override
	@Test
	public void testGetObjectDefinitionObjectRelationshipsPageWithSortInteger()
		throws Exception {

		try (SafeCloseable safeCloseable =
				FeatureFlagTestUtil.setFeatureFlagsWithSafeCloseable(
					true, "LPD-110248")) {

			int maxMetadataPriority =
				ObjectDefinitionTestUtil.getMaxMetadataPriority(
					_objectDefinition1.getObjectDefinitionId());

			testGetObjectDefinitionObjectRelationshipsPageWithSort(
				EntityField.Type.INTEGER,
				(entityField, objectRelationship1, objectRelationship2) -> {
					objectRelationship1.setPriority(maxMetadataPriority + 1000);
					objectRelationship2.setPriority(maxMetadataPriority + 2000);
				});
		}
	}

	@Ignore
	@Override
	@Test
	public void testGraphQLGetObjectRelationship() {
	}

	@Ignore
	@Override
	@Test
	public void testGraphQLGetObjectRelationshipNotFound() {
	}

	@Override
	@Test
	public void testPostObjectDefinitionByExternalReferenceCodeObjectRelationship()
		throws Exception {

		super.
			testPostObjectDefinitionByExternalReferenceCodeObjectRelationship();

		_testPostObjectDefinitionByExternalReferenceCodeObjectRelationshipWithPriority();
	}

	@Override
	@Test
	public void testPostObjectDefinitionObjectRelationship() throws Exception {
		super.testPostObjectDefinitionObjectRelationship();

		ObjectRelationship randomObjectRelationship =
			randomObjectRelationship();

		randomObjectRelationship.setObjectDefinitionExternalReferenceCode2(
			RandomTestUtil.randomString());
		randomObjectRelationship.setObjectDefinitionId2(0L);
		randomObjectRelationship.setObjectDefinitionModifiable2(() -> null);
		randomObjectRelationship.setObjectDefinitionScope2(
			ObjectDefinitionConstants.SCOPE_SITE);
		randomObjectRelationship.setObjectDefinitionSystem2(() -> null);

		ObjectRelationship postObjectRelationship =
			testPostObjectDefinitionObjectRelationship_addObjectRelationship(
				randomObjectRelationship);

		Assert.assertNotNull(
			_objectDefinitionLocalService.
				getObjectDefinitionByExternalReferenceCode(
					randomObjectRelationship.
						getObjectDefinitionExternalReferenceCode2(),
					TestPropsValues.getCompanyId()));

		Assert.assertTrue(
			postObjectRelationship.getObjectDefinitionModifiable2());
		Assert.assertEquals(
			randomObjectRelationship.getObjectDefinitionScope2(),
			postObjectRelationship.getObjectDefinitionScope2());
		Assert.assertFalse(postObjectRelationship.getObjectDefinitionSystem2());

		ObjectRelationship systemObjectRelationship =
			randomObjectRelationship();

		String externalReferenceCode =
			ObjectDefinitionConstants.
				EXTERNAL_REFERENCE_CODE_PREFIX_SYSTEM_OBJECT_DEFINITION +
					RandomTestUtil.randomString();

		systemObjectRelationship.setObjectDefinitionExternalReferenceCode2(
			externalReferenceCode);

		systemObjectRelationship.setObjectDefinitionId2(0L);
		systemObjectRelationship.setObjectDefinitionModifiable2(() -> null);
		systemObjectRelationship.setObjectDefinitionScope2(
			RandomTestUtil.randomString());
		systemObjectRelationship.setObjectDefinitionSystem2(() -> null);

		ObjectRelationship postSystemObjectRelationship =
			testPostObjectDefinitionObjectRelationship_addObjectRelationship(
				systemObjectRelationship);

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.
				getObjectDefinitionByExternalReferenceCode(
					externalReferenceCode, TestPropsValues.getCompanyId());

		Assert.assertTrue(objectDefinition.isSystem());

		Assert.assertTrue(
			postSystemObjectRelationship.getObjectDefinitionSystem2());
	}

	@Override
	@Test
	public void testPutObjectRelationship() throws Exception {
		super.testPutObjectRelationship();

		_testPutObjectRelationshipDescription(Collections.emptyMap());
		_testPutObjectRelationshipDescription(null);
		_testPutObjectRelationshipWithPriority();
	}

	@Override
	@Test
	public void testPutObjectRelationshipByExternalReferenceCode()
		throws Exception {

		// TODO Modify REST builder because of LPS-201121

		ObjectRelationship postObjectRelationship =
			testPutObjectRelationshipByExternalReferenceCode_addObjectRelationship();

		ObjectRelationship randomObjectRelationship =
			randomObjectRelationship();

		ObjectRelationship putObjectRelationship =
			objectRelationshipResource.
				putObjectRelationshipByExternalReferenceCode(
					postObjectRelationship.getExternalReferenceCode(),
					randomObjectRelationship);

		assertEquals(randomObjectRelationship, putObjectRelationship);
		assertValid(putObjectRelationship);

		ObjectRelationship getObjectRelationship =
			objectRelationshipResource.getObjectRelationship(
				putObjectRelationship.getId());

		assertEquals(randomObjectRelationship, getObjectRelationship);
		assertValid(getObjectRelationship);

		ObjectRelationship newObjectRelationship =
			testPutObjectRelationshipByExternalReferenceCode_createObjectRelationship();

		putObjectRelationship =
			objectRelationshipResource.
				putObjectRelationshipByExternalReferenceCode(
					newObjectRelationship.getExternalReferenceCode(),
					newObjectRelationship);

		assertEquals(newObjectRelationship, putObjectRelationship);
		assertValid(putObjectRelationship);

		getObjectRelationship =
			objectRelationshipResource.getObjectRelationship(
				putObjectRelationship.getId());

		assertEquals(newObjectRelationship, getObjectRelationship);

		Assert.assertEquals(
			newObjectRelationship.getExternalReferenceCode(),
			putObjectRelationship.getExternalReferenceCode());

		randomObjectRelationship = randomObjectRelationship();

		randomObjectRelationship.setObjectDefinitionId1((Long)null);

		putObjectRelationship =
			objectRelationshipResource.
				putObjectRelationshipByExternalReferenceCode(
					postObjectRelationship.getExternalReferenceCode(),
					randomObjectRelationship);

		Assert.assertEquals(
			Long.valueOf(_objectDefinition1.getObjectDefinitionId()),
			putObjectRelationship.getObjectDefinitionId1());

		randomObjectRelationship.setObjectDefinitionExternalReferenceCode1(
			(String)null);

		try {
			objectRelationshipResource.
				putObjectRelationshipByExternalReferenceCode(
					postObjectRelationship.getExternalReferenceCode(),
					randomObjectRelationship);

			Assert.fail();
		}
		catch (Problem.ProblemException problemException) {
			Problem problem = problemException.getProblem();

			Assert.assertEquals("NOT_FOUND", problem.getStatus());
			Assert.assertNull(problem.getTitle());
		}
	}

	@Override
	protected String[] getAdditionalAssertFieldNames() {
		return new String[] {"description"};
	}

	@Override
	protected String[] getIgnoredEntityFieldNames() {
		return new String[] {
			"dateCreated", "dateModified", "description", "label", "userId"
		};
	}

	@Override
	protected ObjectRelationship randomObjectRelationship() throws Exception {
		ObjectRelationship objectRelationship =
			super.randomObjectRelationship();

		objectRelationship.setDescription(
			Collections.singletonMap(
				LocaleUtil.US.toString(), RandomTestUtil.randomString()));
		objectRelationship.setEdge(false);
		objectRelationship.setName("a" + RandomTestUtil.randomString());
		objectRelationship.setObjectDefinitionExternalReferenceCode1(
			_objectDefinition1.getExternalReferenceCode());
		objectRelationship.setObjectDefinitionExternalReferenceCode2(
			_objectDefinition2.getExternalReferenceCode());
		objectRelationship.setObjectDefinitionId1(
			_objectDefinition1.getObjectDefinitionId());
		objectRelationship.setObjectDefinitionId2(
			_objectDefinition2.getObjectDefinitionId());
		objectRelationship.setObjectDefinitionModifiable2(true);
		objectRelationship.setObjectDefinitionName2(
			StringUtil.toLowerCase(RandomTestUtil.randomString()));
		objectRelationship.setObjectDefinitionSystem2(false);
		objectRelationship.setParameterObjectFieldId(0L);
		objectRelationship.setParameterObjectFieldName(StringPool.BLANK);
		objectRelationship.setReverse(false);
		objectRelationship.setType(ObjectRelationship.Type.ONE_TO_MANY);

		return objectRelationship;
	}

	@Override
	protected ObjectRelationship
			testDeleteObjectRelationship_addObjectRelationship()
		throws Exception {

		return testPostObjectDefinitionObjectRelationship_addObjectRelationship(
			randomObjectRelationship());
	}

	@Override
	protected ObjectRelationship
			testGetObjectDefinitionByExternalReferenceCodeObjectRelationshipsPage_addObjectRelationship(
				String externalReferenceCode,
				ObjectRelationship objectRelationship)
		throws Exception {

		return testPostObjectDefinitionObjectRelationship_addObjectRelationship(
			randomObjectRelationship());
	}

	@Override
	protected String
		testGetObjectDefinitionByExternalReferenceCodeObjectRelationshipsPage_getExternalReferenceCode() {

		return _objectDefinition1.getExternalReferenceCode();
	}

	@Override
	protected Long
		testGetObjectDefinitionObjectRelationshipsPage_getObjectDefinitionId() {

		return _objectDefinition1.getObjectDefinitionId();
	}

	@Override
	protected ObjectRelationship
			testGetObjectRelationship_addObjectRelationship()
		throws Exception {

		return testPostObjectDefinitionObjectRelationship_addObjectRelationship(
			randomObjectRelationship());
	}

	@Override
	protected ObjectRelationship
			testGraphQLGetObjectDefinitionByExternalReferenceCodeObjectRelationshipsPageObjectDefinitionObjectRelationship_addObjectRelationship(
				String externalReferenceCode,
				ObjectRelationship objectRelationship)
		throws Exception {

		return testPostObjectDefinitionObjectRelationship_addObjectRelationship(
			randomObjectRelationship());
	}

	@Override
	protected ObjectRelationship
			testGraphQLObjectRelationship_addObjectRelationship()
		throws Exception {

		return testPostObjectDefinitionObjectRelationship_addObjectRelationship(
			randomObjectRelationship());
	}

	@Override
	protected Long
		testGraphQLPostObjectDefinitionByExternalReferenceCodeObjectRelationship_getObjectDefinitionId() {

		return _objectDefinition1.getObjectDefinitionId();
	}

	@Override
	protected Long
		testGraphQLPostObjectDefinitionObjectRelationship_getObjectDefinitionId() {

		return _objectDefinition1.getObjectDefinitionId();
	}

	@Override
	protected ObjectRelationship
			testPostObjectDefinitionByExternalReferenceCodeObjectRelationship_addObjectRelationship(
				ObjectRelationship objectRelationship)
		throws Exception {

		return objectRelationshipResource.
			postObjectDefinitionByExternalReferenceCodeObjectRelationship(
				testGetObjectDefinitionByExternalReferenceCodeObjectRelationshipsPage_getExternalReferenceCode(),
				objectRelationship);
	}

	@Override
	protected ObjectRelationship
			testPutObjectRelationship_addObjectRelationship()
		throws Exception {

		return testPostObjectDefinitionObjectRelationship_addObjectRelationship(
			randomObjectRelationship());
	}

	@Override
	protected ObjectRelationship
			testPutObjectRelationshipByExternalReferenceCode_addObjectRelationship()
		throws Exception {

		return testPostObjectDefinitionObjectRelationship_addObjectRelationship(
			randomObjectRelationship());
	}

	private ObjectRelationship _addObjectRelationship(int priority)
		throws Exception {

		ObjectRelationship objectRelationship = randomObjectRelationship();

		objectRelationship.setPriority(priority);

		return testPostObjectDefinitionObjectRelationship_addObjectRelationship(
			objectRelationship);
	}

	private ObjectRelationship _addReverseObjectRelationship()
		throws Exception {

		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.addCustomObjectDefinition();

		ObjectRelationship objectRelationship = randomObjectRelationship();

		objectRelationship.setObjectDefinitionExternalReferenceCode2(
			objectDefinition.getExternalReferenceCode());
		objectRelationship.setObjectDefinitionId2(
			objectDefinition.getObjectDefinitionId());
		objectRelationship.setPriority((Integer)null);
		objectRelationship.setType(ObjectRelationship.Type.MANY_TO_MANY);

		objectRelationship =
			testPostObjectDefinitionObjectRelationship_addObjectRelationship(
				objectRelationship);

		com.liferay.object.model.ObjectRelationship reverseObjectRelationship =
			_objectRelationshipLocalService.fetchReverseObjectRelationship(
				_objectRelationshipLocalService.getObjectRelationship(
					objectRelationship.getId()),
				true);

		return objectRelationshipResource.getObjectRelationship(
			reverseObjectRelationship.getObjectRelationshipId());
	}

	private Long[] _getObjectRelationshipIds(
			ObjectRelationship... objectRelationships)
		throws Exception {

		List<Long> objectRelationshipIds = TransformUtil.transformToList(
			objectRelationships, ObjectRelationship::getId);

		Page<ObjectRelationship> page =
			objectRelationshipResource.
				getObjectDefinitionObjectRelationshipsPage(
					_objectDefinition1.getObjectDefinitionId(), null, null,
					null, null);

		return TransformUtil.transformToArray(
			page.getItems(),
			objectRelationship -> {
				if (!objectRelationshipIds.contains(
						objectRelationship.getId())) {

					return null;
				}

				return objectRelationship.getId();
			},
			Long.class);
	}

	private void _testGetObjectDefinitionObjectRelationshipsPage(
			ObjectRelationship expectedObjectRelationship, Locale locale,
			String search)
		throws Exception {

		User user = testVulcanCRUDItemDelegate_getUser();

		ObjectRelationshipResource objectRelationshipResource =
			ObjectRelationshipResource.builder(
			).authentication(
				user.getEmailAddress(), PropsValues.DEFAULT_ADMIN_PASSWORD
			).endpoint(
				testCompany.getVirtualHostname(),
				PortalUtil.getPortalServerPort(false), "http"
			).locale(
				locale
			).build();

		Page<ObjectRelationship> page =
			objectRelationshipResource.
				getObjectDefinitionObjectRelationshipsPage(
					testGetObjectDefinitionObjectRelationshipsPage_getObjectDefinitionId(),
					search, null, null, null);

		assertEquals(
			Collections.singletonList(expectedObjectRelationship),
			(List<ObjectRelationship>)page.getItems());
	}

	private void _testGetObjectDefinitionObjectRelationshipsPageWithPriority()
		throws Exception {

		try (SafeCloseable safeCloseable =
				FeatureFlagTestUtil.setFeatureFlagsWithSafeCloseable(
					true, "LPD-110248")) {

			int maxMetadataPriority =
				ObjectDefinitionTestUtil.getMaxMetadataPriority(
					_objectDefinition1.getObjectDefinitionId());

			ObjectRelationship objectRelationship1 = _addObjectRelationship(
				maxMetadataPriority + 4000);
			ObjectRelationship objectRelationship2 = _addObjectRelationship(
				maxMetadataPriority + 3000);
			ObjectRelationship objectRelationship3 = _addObjectRelationship(
				maxMetadataPriority + 3000);

			Assert.assertArrayEquals(
				new Long[] {
					objectRelationship2.getId(), objectRelationship3.getId(),
					objectRelationship1.getId()
				},
				_getObjectRelationshipIds(
					objectRelationship1, objectRelationship2,
					objectRelationship3));
		}
	}

	private void _testPostObjectDefinitionByExternalReferenceCodeObjectRelationshipWithPriority()
		throws Exception {

		try (SafeCloseable safeCloseable =
				FeatureFlagTestUtil.setFeatureFlagsWithSafeCloseable(
					true, "LPD-110248")) {

			ObjectRelationship randomObjectRelationship1 =
				randomObjectRelationship();

			int maxMetadataPriority =
				ObjectDefinitionTestUtil.getMaxMetadataPriority(
					_objectDefinition1.getObjectDefinitionId());

			randomObjectRelationship1.setPriority(maxMetadataPriority);

			AssertUtils.assertFailure(
				Problem.ProblemException.class,
				"Priority must be greater than the highest metadata object " +
					"field priority of " + maxMetadataPriority,
				() ->
					testPostObjectDefinitionByExternalReferenceCodeObjectRelationship_addObjectRelationship(
						randomObjectRelationship1));

			randomObjectRelationship1.setPriority(maxMetadataPriority + 2000);

			ObjectRelationship postObjectRelationship1 =
				testPostObjectDefinitionByExternalReferenceCodeObjectRelationship_addObjectRelationship(
					randomObjectRelationship1);

			Assert.assertEquals(
				Integer.valueOf(maxMetadataPriority + 2000),
				postObjectRelationship1.getPriority());

			ObjectRelationship randomObjectRelationship2 =
				randomObjectRelationship();

			randomObjectRelationship2.setPriority((Integer)null);

			ObjectRelationship postObjectRelationship2 =
				testPostObjectDefinitionByExternalReferenceCodeObjectRelationship_addObjectRelationship(
					randomObjectRelationship2);

			ObjectRelationship randomObjectRelationship3 =
				randomObjectRelationship();

			randomObjectRelationship3.setPriority(0);

			ObjectRelationship postObjectRelationship3 =
				testPostObjectDefinitionByExternalReferenceCodeObjectRelationship_addObjectRelationship(
					randomObjectRelationship3);

			Assert.assertEquals(
				Integer.valueOf(postObjectRelationship2.getPriority() + 1000),
				postObjectRelationship3.getPriority());
		}
	}

	private void _testPutObjectRelationshipDescription(
			Map<String, String> descriptionMap)
		throws Exception {

		ObjectRelationship objectRelationship =
			testPostObjectDefinitionObjectRelationship_addObjectRelationship(
				randomObjectRelationship());

		Map<String, String> expectedDescriptionMap =
			objectRelationship.getDescription();

		objectRelationship.setDescription(descriptionMap);

		objectRelationship = objectRelationshipResource.putObjectRelationship(
			objectRelationship.getId(), objectRelationship);

		Assert.assertEquals(
			expectedDescriptionMap, objectRelationship.getDescription());
	}

	private void _testPutObjectRelationshipWithPriority() throws Exception {
		try (SafeCloseable safeCloseable =
				FeatureFlagTestUtil.setFeatureFlagsWithSafeCloseable(
					true, "LPD-110248")) {

			ObjectDefinition objectDefinition =
				_objectDefinitionLocalService.fetchObjectDefinitionByClassName(
					TestPropsValues.getCompanyId(), User.class.getName());

			ObjectRelationship randomObjectRelationship =
				randomObjectRelationship();

			randomObjectRelationship.setPriority((Integer)null);

			ObjectRelationship postObjectRelationship =
				objectRelationshipResource.
					postObjectDefinitionByExternalReferenceCodeObjectRelationship(
						objectDefinition.getExternalReferenceCode(),
						randomObjectRelationship);

			postObjectRelationship.setPriority(
				postObjectRelationship.getPriority() + 1000);

			AssertUtils.assertFailure(
				Problem.ProblemException.class,
				"Priority is not allowed for object relationships of " +
					"unmodifiable system object definitions",
				() -> objectRelationshipResource.putObjectRelationship(
					postObjectRelationship.getId(), postObjectRelationship));

			int maxMetadataPriority1 =
				ObjectDefinitionTestUtil.getMaxMetadataPriority(
					_objectDefinition1.getObjectDefinitionId());

			ObjectRelationship objectRelationship = _addObjectRelationship(
				maxMetadataPriority1 + 2000);

			Assert.assertEquals(
				Integer.valueOf(maxMetadataPriority1 + 2000),
				objectRelationship.getPriority());

			ObjectField objectField = objectRelationship.getObjectField();

			int maxMetadataPriority2 =
				ObjectDefinitionTestUtil.getMaxMetadataPriority(
					_objectDefinition2.getObjectDefinitionId());

			objectField.setPriority(maxMetadataPriority2 + 4000);

			objectRelationship.setPriority(maxMetadataPriority1 + 3000);

			objectRelationship =
				objectRelationshipResource.putObjectRelationship(
					objectRelationship.getId(), objectRelationship);

			Assert.assertEquals(
				Integer.valueOf(maxMetadataPriority1 + 3000),
				objectRelationship.getPriority());

			objectField = objectRelationship.getObjectField();

			Assert.assertEquals(
				Integer.valueOf(maxMetadataPriority2 + 4000),
				objectField.getPriority());

			objectField.setPriority((Integer)null);

			objectRelationship.setPriority((Integer)null);

			objectRelationship =
				objectRelationshipResource.putObjectRelationship(
					objectRelationship.getId(), objectRelationship);

			Assert.assertEquals(
				Integer.valueOf(maxMetadataPriority1 + 3000),
				objectRelationship.getPriority());

			objectField = objectRelationship.getObjectField();

			Assert.assertEquals(
				Integer.valueOf(maxMetadataPriority2 + 4000),
				objectField.getPriority());

			objectField.setPriority(0);

			objectRelationship.setPriority(0);

			objectRelationship =
				objectRelationshipResource.putObjectRelationship(
					objectRelationship.getId(), objectRelationship);

			Assert.assertEquals(
				Integer.valueOf(maxMetadataPriority1 + 3000),
				objectRelationship.getPriority());

			objectField = objectRelationship.getObjectField();

			Assert.assertEquals(
				Integer.valueOf(maxMetadataPriority2 + 4000),
				objectField.getPriority());

			ObjectRelationship reverseObjectRelationship =
				_addReverseObjectRelationship();

			int maxMetadataPriority3 =
				ObjectDefinitionTestUtil.getMaxMetadataPriority(
					reverseObjectRelationship.getObjectDefinitionId1());

			Assert.assertEquals(
				Integer.valueOf(maxMetadataPriority3 + 1000),
				reverseObjectRelationship.getPriority());

			reverseObjectRelationship.setPriority(maxMetadataPriority3 + 2000);

			reverseObjectRelationship =
				objectRelationshipResource.putObjectRelationship(
					reverseObjectRelationship.getId(),
					reverseObjectRelationship);

			Assert.assertEquals(
				Integer.valueOf(maxMetadataPriority3 + 2000),
				reverseObjectRelationship.getPriority());

			_objectDefinitionLocalService.deleteObjectDefinition(
				reverseObjectRelationship.getObjectDefinitionId1());
		}
	}

	@DeleteAfterTestRun
	private ObjectDefinition _objectDefinition1;

	@DeleteAfterTestRun
	private ObjectDefinition _objectDefinition2;

	@Inject
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Inject
	private ObjectRelationshipLocalService _objectRelationshipLocalService;

}