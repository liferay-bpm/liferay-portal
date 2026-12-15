/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {expect, mergeTests} from '@playwright/test';

import {dataApiHelpersTest} from '../../../fixtures/dataApiHelpersTest';
import {featureFlagsTest} from '../../../fixtures/featureFlagsTest';
import {listTypeDefinitionsPagesTest} from '../../../fixtures/listTypeDefinitionsPagesTest';
import {loginTest} from '../../../fixtures/loginTest';
import {getRandomInt} from '../../../utils/getRandomInt';
import {waitForAlert} from '../../../utils/waitForAlert';

export const test = mergeTests(
	dataApiHelpersTest,
	featureFlagsTest({
		'LPD-106273': {enabled: true},
	}),
	listTypeDefinitionsPagesTest,
	loginTest()
);

async function postListTypeDefinitionWithEntries(apiHelpers) {
	const listTypeDefinition =
		await apiHelpers.listTypeAdmin.postRandomListTypeDefinition();

	apiHelpers.data.push({
		id: listTypeDefinition.id,
		type: 'listTypeDefinition',
	});

	const itemNames = ['First', 'Second', 'Third'].map(
		(name) => name + getRandomInt()
	);

	for (const itemName of itemNames) {
		await apiHelpers.listTypeAdmin.postListTypeEntry({
			key: itemName.toLowerCase(),
			listTypeDefinitionExternalReferenceCode:
				listTypeDefinition.externalReferenceCode,
			name_i18n: {en_US: itemName},
		});
	}

	return {itemNames, listTypeDefinition};
}

test(
	'can move a picklist item in the items table',
	{tag: '@LPD-121920'},
	async ({apiHelpers, listTypeDefinitionPage, page}) => {
		const {itemNames, listTypeDefinition} =
			await postListTypeDefinitionWithEntries(apiHelpers);

		await listTypeDefinitionPage.goto();

		await page.getByRole('link', {name: listTypeDefinition.name}).click();

		const itemLinks = listTypeDefinitionPage.frameLocator.locator(
			'.orderable-table .table-list-title a'
		);

		await expect(itemLinks).toHaveText(itemNames);

		await listTypeDefinitionPage.frameLocator
			.getByRole('button', {name: `Drag ${itemNames[0]}`})
			.focus();

		await page.keyboard.press('Enter');
		await page.keyboard.press('ArrowDown');
		await page.keyboard.press('Enter');

		await expect(itemLinks).toHaveText([
			itemNames[1],
			itemNames[0],
			itemNames[2],
		]);

		await listTypeDefinitionPage.frameLocator
			.getByPlaceholder('Search')
			.fill(itemNames[0]);

		await expect(itemLinks).toHaveText([itemNames[0]]);
	}
);

test(
	'saves the order of the picklist items only when the picklist is saved',
	{tag: '@LPD-121921'},
	async ({apiHelpers, listTypeDefinitionPage, page}) => {
		const {itemNames, listTypeDefinition} =
			await postListTypeDefinitionWithEntries(apiHelpers);

		const itemLinks = listTypeDefinitionPage.frameLocator.locator(
			'.orderable-table .table-list-title a'
		);

		const moveFirstItemToEnd = async () => {
			await listTypeDefinitionPage.frameLocator
				.getByRole('button', {name: `Drag ${itemNames[0]}`})
				.focus();

			await page.keyboard.press('Enter');
			await page.keyboard.press('ArrowDown');
			await page.keyboard.press('ArrowDown');
			await page.keyboard.press('Enter');

			await expect(itemLinks).toHaveText([
				itemNames[1],
				itemNames[2],
				itemNames[0],
			]);
		};

		await listTypeDefinitionPage.goto();

		await page.getByRole('link', {name: listTypeDefinition.name}).click();

		await expect(itemLinks).toHaveText(itemNames);

		await moveFirstItemToEnd();

		await page.reload();

		await page.getByRole('link', {name: listTypeDefinition.name}).click();

		await expect(itemLinks).toHaveText(itemNames);

		await moveFirstItemToEnd();

		await listTypeDefinitionPage.sidebarSaveButton.click();

		await waitForAlert(
			page,
			'Success:The picklist was updated successfully.'
		);

		await page.getByRole('link', {name: listTypeDefinition.name}).click();

		await expect(itemLinks).toHaveText([
			itemNames[1],
			itemNames[2],
			itemNames[0],
		]);
	}
);
