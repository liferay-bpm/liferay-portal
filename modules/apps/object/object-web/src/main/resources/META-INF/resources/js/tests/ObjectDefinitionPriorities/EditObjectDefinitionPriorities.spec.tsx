/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {render, screen} from '@testing-library/react';
import fetchMock from 'fetch-mock';
import React from 'react';

import '@testing-library/jest-dom';

import EditObjectDefinitionPriorities from '../../components/ObjectDefinitionPriorities/EditObjectDefinitionPriorities';

afterEach(() => {
	fetchMock.hardReset();
});

describe('EditObjectDefinitionPriorities', () => {
	it('lists the fields and relationships to drag', async () => {
		fetchMock.mockGlobal();

		fetchMock.get(
			'/o/object-admin/v1.0/object-definitions/by-external-reference-code/THREAD',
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
			<EditObjectDefinitionPriorities objectDefinitionExternalReferenceCode="THREAD" />
		);

		await screen.findByText('arrange-fields-and-relationships');

		const rows = screen
			.getAllByRole('row')
			.slice(1)
			.map((row) => (row as HTMLTableRowElement).cells[1].textContent);

		expect(rows).toEqual(['Title', 'Create Date', 'Messages']);
		expect(screen.getAllByRole('button', {name: /^drag/})).toHaveLength(3);
		expect(screen.getByRole('button', {name: 'save'})).toBeDisabled();
	});
});
