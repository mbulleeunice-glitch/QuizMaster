"""Ajout du conseil de révision (advice) aux questions.

Revision ID: 0002
Revises: 0001
Create Date: 2027-01-01

La valeur par défaut vide permet de migrer les bases existantes sans
réécrire les anciennes questions : elles n'auront simplement pas de conseil.
"""

import sqlalchemy as sa
from alembic import op

revision = '0002'
down_revision = '0001'
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.add_column(
        'questions',
        sa.Column('advice', sa.Text(), nullable=False, server_default=''),
    )


def downgrade() -> None:
    op.drop_column('questions', 'advice')
