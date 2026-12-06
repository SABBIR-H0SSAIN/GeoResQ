(() => {
    const toggle = document.querySelector('.workspace-toggle');
    const menu = document.getElementById('workspace-menu');
    const compact = window.matchMedia('(max-width: 58rem)');

    function showMenu(expanded) {
        menu.hidden = !expanded;
        toggle.setAttribute('aria-expanded', String(expanded));
    }

    function syncLayout() {
        toggle.hidden = !compact.matches;
        showMenu(!compact.matches);
    }

    toggle.addEventListener('click', () => showMenu(menu.hidden));
    menu.addEventListener('keydown', event => {
        if (compact.matches && event.key === 'Escape') {
            showMenu(false);
            toggle.focus();
        }
    });
    compact.addEventListener('change', syncLayout);
    syncLayout();
})();
