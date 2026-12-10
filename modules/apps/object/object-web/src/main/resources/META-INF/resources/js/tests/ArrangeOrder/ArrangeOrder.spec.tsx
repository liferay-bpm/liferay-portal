/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {render, screen} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import fetchMock from 'fetch-mock';
import React from 'react';

import '@testing-library/jest-dom';

import ArrangeOrder from '../../components/ArrangeOrder/ArrangeOrder';

afterEach(() => {
	fetchMock.hardReset();
});

const renderArrangeOrder = async () => {
	const objectDefinitionExternalReferenceCode = String(Math.random());

	fetchMock.mockGlobal();

	fetchMock.get(
		`/o/object-admin/v1.0/object-definitions/by-external-reference-code/${objectDefinitionExternalReferenceCode}`,
		{
			defaultLanguageId: 'en_US',
			label: {en_US: 'Thread'},
			name: 'Thread',
			objectFields: [
				{
					businessType: 'Text',
					id: 1,
					label: {en_US: 'Title'},
					name: 'title',
					system: false,
				},
				{
					businessType: 'DateTime',
					id: 2,
					label: {en_US: 'Create Date'},
					name: 'createDate',
					system: true,
				},
			],
			objectRelationships: [
				{
					id: 3,
					label: {en_US: 'Messages'},
					name: 'messages',
					system: false,
					type: 'oneToMany',
				},
			],
		}
	);

	render(
		<ArrangeOrder
			metadataObjectFieldNames={['createDate']}
			objectDefinitionExternalReferenceCode={
				objectDefinitionExternalReferenceCode
			}
		/>
	);

	await screen.findByText('arrange-fields-and-relationships');
};

describe('ArrangeOrder', () => {
	it('lists the fields and relationships to drag', async () => {
		await renderArrangeOrder();

		const rows = screen
			.getAllByRole('row')
			.slice(1)
			.map((row) => (row as HTMLTableRowElement).cells[1].textContent);

		expect(rows).toEqual(['Title', 'Messages']);
		expect(screen.getAllByRole('button', {name: /^drag/})).toHaveLength(2);
		expect(screen.getByRole('button', {name: 'save'})).toBeDisabled();
	});

	it('locks the fixed fields shown with the checkbox', async () => {
		await renderArrangeOrder();

		await userEvent.click(screen.getByLabelText('show-fixed-fields-x'));

		expect(screen.getByText('Create Date')).toBeInTheDocument();
		expect(
			screen.getByTitle('liferay-sets-the-order-of-fixed-fields')
		).toBeInTheDocument();
		expect(screen.getAllByRole('button', {name: /^drag/})).toHaveLength(2);
	});

	it('locks the searched fields and relationships', async () => {
		await renderArrangeOrder();

		await userEvent.type(screen.getByPlaceholderText('search'), 'mess');

		expect(screen.getAllByRole('row')).toHaveLength(2);
		expect(
			screen.getByTitle('clear-the-search-to-arrange-the-order')
		).toBeInTheDocument();
		expect(
			screen.queryByRole('button', {name: /^drag/})
		).not.toBeInTheDocument();
	});
});
