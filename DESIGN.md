# Système de design — Gestion Boutique

Système « Le comptoir » : un thème clair, sobre et professionnel pour une
application de gestion de boutique (POS, stock, livraisons, rapports) rendue
en **JSP + Bootstrap 5.3** côté serveur. Mode visiteur : **Operate** (outil de
travail — la lisibilité et la cohérence priment sur l'expression).

Ce document décrit les tokens et composants livrés par l'issue **U1**. Il sert
de référence à l'issue **U2** (déclinaison sur chaque page).

- **Source des tokens et composants :** `src/main/webapp/resources/css/theme.css`
- **Shell de l'application :** `src/main/webapp/resources/css/dashboard.css`
- **Écrans d'authentification :** `src/main/webapp/resources/css/auth.css`
- **Sidecar machine :** `.impeccable/design.json`

Tous les tokens sont des variables CSS exposées sur `:root` dans `theme.css`.
Référez-vous **toujours** aux tokens (ex. `var(--brand-600)`), jamais à des
valeurs codées en dur.

---

## 1. Chargement

`theme.css` doit être chargé **après** Bootstrap et **avant** les feuilles de
mise en page. Ordre dans `base.jsp` (pages applicatives) :

```
bootstrap.min.css → bootstrap-icons.css → theme.css → dashboard.css
```

Écrans d'auth (`login.jsp`, `register.jsp`) :

```
bootstrap.min.css → bootstrap-icons.css → theme.css → auth.css
```

Les ressources (Bootstrap, icônes **et les polices d'icônes**
`resources/css/fonts/bootstrap-icons.woff2|woff`) sont servies **localement** —
aucune dépendance CDN.

---

## 2. Tokens

### Couleur de marque — vert comptoir

| Token | Valeur | Usage |
|---|---|---|
| `--brand-50` | `#e8f4ef` | fonds teintés, survol léger |
| `--brand-100` | `#cfe8de` | bordures teintées, sélection |
| `--brand-300` | `#6fbca0` | icônes/accents sur fond sombre |
| `--brand-500` | `#138060` | focus des champs |
| `--brand-600` | `#0b6e50` | **action primaire** (texte blanc ≥ 5.3:1) |
| `--brand-700` | `#085a41` | survol primaire, liens |
| `--brand-800` | `#06432f` | actif / liens survolés |

### Encre & neutres chauds

| Token | Valeur | Usage |
|---|---|---|
| `--ink-900` | `#16231f` | titres, fond de la barre latérale |
| `--ink-700` | `#34423d` | texte courant |
| `--muted` | `#647069` | texte secondaire (≥ 4.5:1) |
| `--border` | `#e2e8e4` | bordures standard |
| `--border-strong` | `#cfd8d2` | bordures de champs |
| `--ground` | `#f5f8f6` | fond de l'application (papier chaud) |
| `--surface` | `#ffffff` | cartes, panneaux |
| `--surface-alt` | `#f0f4f1` | lignes alternées, zones calmes |

### Couleurs d'état

Chaque état a une couleur pleine, un fond tamisé (`-bg`) et une encre foncée
(`-ink`) pour un texte lisible sur le fond tamisé.

| État | Plein | Fond | Encre |
|---|---|---|---|
| Succès | `--success` `#1c7d54` | `--success-bg` | `--success-ink` `#0f5e3d` |
| Avertissement | `--warning` `#b4760a` | `--warning-bg` | `--warning-ink` `#8a5a00` |
| Danger | `--danger` `#c23b2e` | `--danger-bg` | `--danger-ink` `#9a2a20` |
| Info | `--info` `#1d6f91` | `--info-bg` | `--info-ink` `#155369` |

### Typographie

- **Famille** (`--font-sans`) : pile système humaniste
  (`"Segoe UI", system-ui, -apple-system, Roboto, …`). Pas de police d'affichage
  costumée : outil de travail.
- **Échelle** : `--fs-xs` .78 · `--fs-sm` .875 · `--fs-base` 1 · `--fs-lg` 1.125 ·
  `--fs-xl` 1.375 · `--fs-2xl` 1.75 · `--fs-3xl` 2.25 (rem).
- **Hauteurs de ligne** : `--lh-tight` 1.2 (titres) · `--lh-base` 1.55 (texte).
- Titres : poids 600–700, `letter-spacing: -0.01em` à `-0.02em`.
- `.tabular` / `.amount` / `.num` : chiffres tabulaires pour aligner montants et
  quantités.

### Espacement (base 4px)

`--space-1` .25 · `--space-2` .5 · `--space-3` .75 · `--space-4` 1 ·
`--space-5` 1.5 · `--space-6` 2 · `--space-7` 3 (rem).

### Rayons

`--radius-sm` 6px (champs, boutons) · `--radius` 10px · `--radius-lg` 16px
(cartes) · `--radius-pill` 999px (badges).

### Ombres (offset + flou doux, jamais de halo plat)

`--shadow-sm` · `--shadow-md` · `--shadow-lg` · `--ring` (anneau de focus marque).

### Dimensions du shell

`--sidebar-width` 256px · `--header-height` 68px.

---

## 3. Composants de base

Tous construits par-dessus les composants Bootstrap, via les variables
`--bs-*` au niveau du composant (compatibles Bootstrap 5.3).

- **Boutons** — `.btn-primary` (vert comptoir), `.btn-secondary` (surface +
  bordure), `.btn-light`, `.btn-outline-primary`, `.btn-danger`,
  `.btn-outline-secondary`. États survol/actif/désactivé inclus ; léger
  enfoncement au clic.
- **Champs** — `.form-control`, `.form-select`, `.form-label`,
  `.input-group-text`, cases à cocher. Focus = bordure marque + `--ring` ;
  le groupe de saisie entier réagit au focus (`:focus-within`).
- **Cartes** — `.card` (rayon `--radius-lg`, ombre `--shadow-sm`).
  `.card-interactive` ajoute un lift discret au survol.
- **Tableaux** — `.table` thématisé ; en-têtes en majuscules tamisées ;
  `.table-hover` surligne en `--brand-50`. Motif réutilisable : envelopper
  dans `.table-card` (bordure + rayon + ombre + coins arrondis).
- **Badges de statut** — `.status-badge` + modificateur :
  `.is-success` · `.is-warning` · `.is-danger` · `.is-info` · `.is-neutral`.
  Pastille + libellé en pilule tamisée. (Les `.badge` Bootstrap restent
  thématisés aussi.)
- **Alertes** — `.alert-success|danger|warning|info`, fond tamisé + bordure
  teintée (pas de bordure latérale épaisse). Précéder le texte d'une icône
  `bi` dans un `<span>`.
- **Menus déroulants** — thématisés pour l'en-tête (ombre, survol `--brand-50`).

### Surfaces du navigateur

Sélection de texte, anneau de focus (`:focus-visible`) et barre de défilement
sont tous teintés depuis la palette.

---

## 4. Mise en page (shell)

Défini dans `dashboard.css`, assemblé par `base.jsp` :

- **Barre latérale** (`.sidebar`) — fond `--ink-900`, fixe, pleine hauteur,
  marque en haut. Les `.nav-link` sont discrets ; `.active` reçoit un fond
  teinté marque **et le rail vertical vert** (signature du système). Lien de
  déconnexion = `.logout-link` (ton danger). Séparateur = `.sidebar-separator`.
- **En-tête** (`.header`) — fixe, blanc, recherche + notifications + menu
  utilisateur.
- **Contenu** (`.content-wrapper`) — fond `--ground`, décalé sous l'en-tête.
  En-tête de page réutilisable : `.page-header` + `.page-title` +
  `.page-subtitle`.
- **Pied** (`.footer`) — sobre, en bas du contenu.
- **Responsive** — sous 992px, la barre latérale coulisse (`.sidebar.active`)
  et l'en-tête/contenu passent pleine largeur.

### Vitrine : écran de connexion

`login.jsp` + `auth.css` : disposition scindée marque / formulaire. Panneau de
marque vert comptoir (icône, marque, accroche, points clés) à gauche ; carte de
connexion à droite. Sous 860px, les deux s'empilent (le panneau devient un
bandeau compact).

---

## 5. Conventions produit

- **Langue** : tout le texte d'interface est en **français**.
- **Montants** : en **XOF (FCFA), sans décimales**, alignés à droite avec
  `.amount` / `.num`. Exemple d'affichage : `18 500 FCFA`. Côté JSP, formater
  avec `<fmt:formatNumber>` en motif entier :
  `<fmt:formatNumber value="${montant}" pattern="#,##0"/> FCFA`.
  La page doit alors importer la taglib `fmt` :
  `<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>`.
- **Icônes** : Bootstrap Icons (`bi bi-*`) uniquement — jamais d'emoji en guise
  d'icône.

---

## 6. Déclinaison (issue U2)

Pour chaque page de contenu :

1. Remplacer les blocs `<style>` en ligne restants par les classes du système.
2. Envelopper les tableaux de données dans `.table-card` et utiliser
   `.status-badge` pour les statuts (stock, état de livraison, etc.).
3. Utiliser `.page-header` / `.page-title` en tête de chaque vue.
4. N'utiliser que les classes de boutons et de champs thématisées.
5. Appliquer les conventions XOF et français ci-dessus.

Ne jamais réintroduire de dépendance CDN ni de couleur codée en dur hors tokens.

---

## 7. Notes de compatibilité

- `theme.css` utilise `color-mix()` pour quelques bordures teintées et le
  soulignement des liens (Chrome/Edge 111+, Safari 16.2+, Firefox 113+). Sur un
  navigateur plus ancien, ces détails retombent proprement (bordure
  transparente, soulignement par défaut) sans casser la mise en page.
- Icônes Bootstrap Icons servies localement depuis
  `resources/css/fonts/bootstrap-icons.woff2|woff`.
