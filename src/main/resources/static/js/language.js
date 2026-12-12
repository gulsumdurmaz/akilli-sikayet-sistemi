(() => {
    const storageKey = "gaziPortalLanguage";
    const allowed = new Set(["tr", "en"]);
    let language = allowed.has(localStorage.getItem(storageKey)) ? localStorage.getItem(storageKey) : "tr";

    function renderPickers() {
        document.querySelectorAll("[data-language-picker]").forEach(picker => {
            const trigger = picker.querySelector(".language-trigger");
            if (!trigger) return;
            trigger.dataset.currentLanguage = language;
            trigger.setAttribute("aria-label", language === "tr" ? "Dil: Türkçe" : "Language: English");
            picker.querySelectorAll("[data-language-option]").forEach(option => {
                const selected = option.dataset.languageOption === language;
                option.setAttribute("aria-checked", String(selected));
                const check = option.querySelector(".language-check");
                if (check) check.textContent = selected ? "✓" : "";
            });
            const heading = picker.querySelector("[data-language-heading]");
            if (heading) heading.textContent = language === "tr" ? "Arayüz dili" : "Interface language";
        });
    }

    function closePickers() {
        document.querySelectorAll("[data-language-picker]").forEach(picker => {
            const menu = picker.querySelector(".language-menu");
            const trigger = picker.querySelector(".language-trigger");
            if (menu) menu.hidden = true;
            if (trigger) trigger.setAttribute("aria-expanded", "false");
        });
    }

    window.setPortalLanguage = nextLanguage => {
        if (!allowed.has(nextLanguage)) return;
        language = nextLanguage;
        localStorage.setItem(storageKey, language);
        document.documentElement.lang = language;
        renderPickers();
        closePickers();
        document.dispatchEvent(new CustomEvent("portal-language-change", { detail: { language } }));
    };
    window.getPortalLanguage = () => language;

    document.addEventListener("click", event => {
        const option = event.target.closest("[data-language-option]");
        if (option) {
            window.setPortalLanguage(option.dataset.languageOption);
            return;
        }
        const trigger = event.target.closest(".language-trigger");
        if (trigger) {
            const picker = trigger.closest("[data-language-picker]");
            const menu = picker.querySelector(".language-menu");
            const willOpen = menu.hidden;
            closePickers();
            menu.hidden = !willOpen;
            trigger.setAttribute("aria-expanded", String(willOpen));
            return;
        }
        if (!event.target.closest("[data-language-picker]")) closePickers();
    });
    document.addEventListener("keydown", event => {
        if (event.key === "Escape") closePickers();
    });
    document.addEventListener("DOMContentLoaded", () => {
        document.documentElement.lang = language;
        renderPickers();
    });
})();
