/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayButton from '@clayui/button';
import ClayIcon from '@clayui/icon';
import {FrontendDataSetContext} from '@liferay/frontend-data-set-web';
import React, {useContext} from 'react';

export default function EditObjectDefinitionPrioritiesButton({
	url,
}: {
	url: string;
}) {
	const {openSidePanel} = useContext(FrontendDataSetContext);

	return (
		<div className="container-fluid d-flex justify-content-end mt-4 pt-2">
			<ClayButton
				displayType="secondary"
				onClick={() => openSidePanel({url})}
				size="sm"
			>
				<span className="inline-item inline-item-before">
					<ClayIcon symbol="order-list-up" />
				</span>

				{Liferay.Language.get('arrange-order')}
			</ClayButton>
		</div>
	);
}
